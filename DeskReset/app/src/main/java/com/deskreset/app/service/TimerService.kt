package com.deskreset.app.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.deskreset.app.MainActivity
import com.deskreset.app.R
import com.deskreset.app.data.Settings
import com.deskreset.app.data.SettingsRepository
import com.deskreset.app.domain.DeskResetEngine
import com.deskreset.app.domain.MovementData
import com.deskreset.app.domain.Phase
import com.deskreset.app.domain.SessionState
import com.deskreset.app.sensors.MovementTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil

/**
 * Foreground Service que mantiene vivo el ciclo:
 *   WORKING -> ALARM_SENSORS -> ALARM_CAMERA -> (validado) -> WORKING ...
 * La alarma NO se detiene hasta que se completen las dos fases de validación.
 */
class TimerService : Service() {

    companion object {
        private const val ACTION_START = "com.deskreset.app.START"
        private const val ACTION_STOP = "com.deskreset.app.STOP"
        private const val ACTION_ALARM_DUE = "com.deskreset.app.ALARM_DUE"
        private const val ACTION_TARGET_VERIFIED = "com.deskreset.app.TARGET_VERIFIED"

        private const val CH_TIMER = "deskreset_timer"
        private const val CH_ALARM = "deskreset_alarm"
        private const val NOTIF_ID = 1

        fun start(ctx: Context) = ContextCompat.startForegroundService(
            ctx, Intent(ctx, TimerService::class.java).setAction(ACTION_START)
        )

        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, TimerService::class.java).setAction(ACTION_STOP))
        }

        /** Llamado por la UI cuando la cámara confirmó el objeto/QR. */
        fun verifyTarget(ctx: Context) {
            ctx.startService(Intent(ctx, TimerService::class.java).setAction(ACTION_TARGET_VERIFIED))
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var trackerJob: Job? = null

    private lateinit var repo: SettingsRepository
    private lateinit var tracker: MovementTracker
    private lateinit var alarm: AlarmController
    private lateinit var alarmManager: AlarmManager
    private lateinit var nm: NotificationManager

    private var settings = Settings()
    private var endElapsed = 0L

    override fun onCreate() {
        super.onCreate()
        repo = SettingsRepository(this)
        tracker = MovementTracker(this)
        alarm = AlarmController(this)
        alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createChannels()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                goForeground(buildNotification("DeskReset", "Iniciando…", alarm = false))
                if (DeskResetEngine.state.value.phase == Phase.IDLE) {
                    scope.launch {
                        settings = repo.settings.first()
                        beginWork()
                    }
                }
            }
            ACTION_ALARM_DUE -> {
                if (DeskResetEngine.state.value.phase == Phase.WORKING) triggerAlarm()
                else if (DeskResetEngine.state.value.phase == Phase.IDLE) stopSelf()
            }
            ACTION_TARGET_VERIFIED -> {
                if (DeskResetEngine.state.value.phase == Phase.ALARM_CAMERA) completeBreak()
            }
            ACTION_STOP -> {
                // Solo se permite cancelar mientras se trabaja (no durante la alarma)
                if (DeskResetEngine.state.value.phase != Phase.ALARM_SENSORS &&
                    DeskResetEngine.state.value.phase != Phase.ALARM_CAMERA
                ) shutdown()
            }
        }
        return START_NOT_STICKY
    }

    // ---------- Máquina de estados ----------

    private fun beginWork() {
        val secs = if (settings.demoMode) 10 else settings.workMinutes * 60
        endElapsed = SystemClock.elapsedRealtime() + secs * 1000L
        scheduleAlarmClock(secs)
        DeskResetEngine.update {
            it.copy(
                phase = Phase.WORKING,
                remainingSeconds = secs,
                totalSeconds = secs,
                movement = MovementData()
            )
        }
        notifyState("En enfoque", formatTime(secs), alarm = false)

        tickJob?.cancel()
        tickJob = scope.launch {
            var lastShown = -1
            while (isActive) {
                val rem = ceil((endElapsed - SystemClock.elapsedRealtime()) / 1000.0)
                    .toInt().coerceAtLeast(0)
                if (rem != lastShown) {
                    lastShown = rem
                    DeskResetEngine.update { it.copy(remainingSeconds = rem) }
                    notifyState("En enfoque", formatTime(rem), alarm = false)
                }
                if (rem <= 0) {
                    triggerAlarm()
                    break
                }
                delay(250)
            }
        }
    }

    private fun triggerAlarm() {
        if (DeskResetEngine.state.value.phase != Phase.WORKING) return
        tickJob?.cancel()
        cancelAlarmClock()
        DeskResetEngine.update { it.copy(phase = Phase.ALARM_SENSORS, remainingSeconds = 0) }
        notifyState("¡Hora de moverte!", "Levántate y camina para apagar la alarma", alarm = true)
        alarm.start()

        tracker.start(settings.elevationThresholdM)
        trackerJob?.cancel()
        trackerJob = scope.launch {
            tracker.data.collect { m ->
                DeskResetEngine.update { it.copy(movement = m) }
                if (m.steps >= settings.requiredSteps && m.elevationReached) {
                    tracker.stop()
                    DeskResetEngine.update { it.copy(phase = Phase.ALARM_CAMERA) }
                    notifyState("Último paso", "Escanea tu objetivo con la cámara", alarm = true)
                    trackerJob?.cancel()
                }
            }
        }
    }

    private fun completeBreak() {
        alarm.stop()
        DeskResetEngine.update { it.copy(completedCycles = it.completedCycles + 1) }
        scope.launch {
            settings = repo.settings.first()
            beginWork()
        }
    }

    private fun shutdown() {
        tickJob?.cancel()
        trackerJob?.cancel()
        tracker.stop()
        alarm.stop()
        cancelAlarmClock()
        DeskResetEngine.update { SessionState(completedCycles = it.completedCycles) }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        tracker.stop()
        alarm.stop()
        cancelAlarmClock()
        DeskResetEngine.update { SessionState(completedCycles = it.completedCycles) }
        scope.cancel()
        super.onDestroy()
    }

    // ---------- AlarmManager (compatible con Android 12+ y Doze) ----------

    private fun scheduleAlarmClock(seconds: Int) {
        val whenMs = System.currentTimeMillis() + seconds * 1000L
        val pendingIntent = dueIntent()

        val canScheduleExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()

        if (canScheduleExact) {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(whenMs, openAppIntent()),
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                whenMs,
                pendingIntent
            )
        }
    }

    private fun cancelAlarmClock() {
        runCatching { alarmManager.cancel(dueIntent()) }
    }

    private fun dueIntent(): PendingIntent = PendingIntent.getService(
        this, 1,
        Intent(this, TimerService::class.java).setAction(ACTION_ALARM_DUE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    // ---------- Notificaciones ----------

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CH_TIMER, "Temporizador", NotificationManager.IMPORTANCE_LOW)
            )
            nm.createNotificationChannel(
                NotificationChannel(CH_ALARM, "Alarma de pausa activa", NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(null, null) // el sonido lo reproduce AlarmController
                    enableVibration(false)
                }
            )
        }
    }

    private fun buildNotification(title: String, text: String, alarm: Boolean): Notification {
        val pi = openAppIntent()
        val b = NotificationCompat.Builder(this, if (alarm) CH_ALARM else CH_TIMER)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setOngoing(true)
            .setOnlyAlertOnce(!alarm)
            .setCategory(if (alarm) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_PROGRESS)
        if (alarm) b.setPriority(NotificationCompat.PRIORITY_MAX).setFullScreenIntent(pi, true)
        return b.build()
    }

    private fun notifyState(title: String, text: String, alarm: Boolean) {
        nm.notify(NOTIF_ID, buildNotification(title, text, alarm))
    }

    private fun goForeground(n: Notification) {
        ServiceCompat.startForeground(
            this, NOTIF_ID, n,
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        )
    }

    private fun formatTime(s: Int) = "%02d:%02d".format(s / 60, s % 60)
}