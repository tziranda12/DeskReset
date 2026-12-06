package com.deskreset.app.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.deskreset.app.domain.MovementData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Validación física con SensorManager:
 *  - Acelerómetro: detector de pasos (picos de aceleración lineal con intervalo mínimo).
 *  - Barómetro: altitud relativa (suavizada) respecto a la lectura inicial; cuando el cambio
 *    supera el umbral se considera que el usuario se levantó de la silla (queda "latcheado").
 * Si el teléfono no tiene barómetro, la elevación se da por cumplida y solo se validan pasos.
 */
class MovementTracker(context: Context) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accel: Sensor? = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val baro: Sensor? = sm.getDefaultSensor(Sensor.TYPE_PRESSURE)

    private val _data = MutableStateFlow(MovementData())
    val data: StateFlow<MovementData> = _data.asStateFlow()

    private var threshold = 0.3f
    private var running = false

    // Pasos
    private val gravity = FloatArray(3)
    private var gravityReady = false
    private var steps = 0
    private var lastStepMs = 0L

    // Barómetro
    private var baselineSum = 0f
    private var baselineCount = 0
    private var baselineAlt = 0f
    private var ema = 0f
    private var latched = false

    fun start(elevationThresholdM: Float) {
        stop()
        threshold = elevationThresholdM
        steps = 0; lastStepMs = 0L; gravityReady = false
        baselineSum = 0f; baselineCount = 0; latched = false
        _data.value = MovementData(hasBarometer = baro != null, elevationReached = baro == null)
        running = true
        accel?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        baro?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    fun stop() {
        if (running) sm.unregisterListener(this)
        running = false
    }

    override fun onSensorChanged(e: SensorEvent) {
        when (e.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> handleAccel(e)
            Sensor.TYPE_PRESSURE -> handlePressure(e.values[0])
        }
    }

    private fun handleAccel(e: SensorEvent) {
        val v = e.values
        if (!gravityReady) {
            for (i in 0..2) gravity[i] = v[i]; gravityReady = true; return
        }
        val alpha = 0.8f
        var sum = 0f
        for (i in 0..2) {
            gravity[i] = alpha * gravity[i] + (1 - alpha) * v[i]
            val lin = v[i] - gravity[i]
            sum += lin * lin
        }
        val mag = sqrt(sum)
        val nowMs = e.timestamp / 1_000_000L
        if (mag > STEP_THRESHOLD && nowMs - lastStepMs > MIN_STEP_INTERVAL_MS) {
            lastStepMs = nowMs
            steps++
            _data.value = _data.value.copy(steps = steps)
        }
    }

    private fun handlePressure(hPa: Float) {
        val alt = SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, hPa)
        if (baselineCount < BASELINE_SAMPLES) {
            baselineSum += alt; baselineCount++
            if (baselineCount == BASELINE_SAMPLES) {
                baselineAlt = baselineSum / BASELINE_SAMPLES
                ema = baselineAlt
            }
            return
        }
        ema = EMA_ALPHA * alt + (1 - EMA_ALPHA) * ema
        val delta = ema - baselineAlt
        if (abs(delta) >= threshold) latched = true
        _data.value = _data.value.copy(elevationDeltaM = delta, elevationReached = latched)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val STEP_THRESHOLD = 2.0f        // m/s² de aceleración lineal
        const val MIN_STEP_INTERVAL_MS = 350L  // evita contar sacudidas muy rápidas
        const val BASELINE_SAMPLES = 15
        const val EMA_ALPHA = 0.15f
    }
}
