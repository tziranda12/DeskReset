package com.deskreset.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deskreset.app.domain.Phase
import com.deskreset.app.ui.AlarmCameraScreen
import com.deskreset.app.ui.DeskResetTheme
import com.deskreset.app.ui.HomeScreen
import com.deskreset.app.ui.MainViewModel
import com.deskreset.app.ui.SensorValidationScreen
import com.deskreset.app.ui.SettingsScreen

private enum class Screen { HOME, SETTINGS }

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeskResetTheme {
                Surface(Modifier.fillMaxSize()) { DeskResetApp(vm) }
            }
        }
    }
}

@Composable
private fun DeskResetApp(vm: MainViewModel) {
    val context = LocalContext.current
    val state by vm.session.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }

    val inAlarm = state.phase == Phase.ALARM_SENSORS || state.phase == Phase.ALARM_CAMERA

    // Durante la alarma no se puede salir con "atrás" y la pantalla se mantiene encendida
    BackHandler(enabled = inAlarm) { }
    val view = LocalView.current
    DisposableEffect(inAlarm) {
        view.keepScreenOn = inAlarm
        onDispose { view.keepScreenOn = false }
    }

    // Permiso de notificaciones (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { vm.startSession() }

    fun requestAndStart() {
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isEmpty()) vm.startSession() else permissionLauncher.launch(needed.toTypedArray())
    }

    Surface(Modifier.fillMaxSize()) {
        when {
            state.phase == Phase.ALARM_SENSORS -> SensorValidationScreen(state, settings)
            state.phase == Phase.ALARM_CAMERA -> AlarmCameraScreen(settings)
            screen == Screen.SETTINGS -> SettingsScreen(
                initial = settings,
                editable = state.phase == Phase.IDLE,
                onSave = vm::saveSettings,
                onBack = { screen = Screen.HOME },
                onPickTarget = {}
            )
            screen == Screen.PROFILE -> ProfileScreen(
                photo = photo,
                message = message,
                onPhotoSelected = profileVm::onPhotoSelected,
                onMessageShown = profileVm::messageShown,
                onBack = { screen = Screen.HOME }
            )
            else -> HomeScreen(
                state = state,
                settings = settings,
                onStart = ::requestAndStart,
                onStop = vm::stopSession,
                onSettings = { screen = Screen.SETTINGS }
            )
        }
    }
}