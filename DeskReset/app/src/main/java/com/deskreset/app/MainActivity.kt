package com.deskreset.app

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deskreset.app.domain.Phase
import com.deskreset.app.ui.AlarmCameraScreen
import com.deskreset.app.ui.DeskResetTheme
import com.deskreset.app.ui.HomeScreen
import com.deskreset.app.ui.MainViewModel
import com.deskreset.app.ui.SensorValidationScreen
import com.deskreset.app.ui.SettingsScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private enum class Screen { HOME, SETTINGS, PROFILE }

class ProfileViewModel : ViewModel() {
    private val _photo = MutableStateFlow<Uri?>(null)
    val photo: StateFlow<Uri?> = _photo.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun onPhotoSelected(uri: Uri?) {
        _photo.value = uri
        _message.value = if (uri != null) "Foto de perfil actualizada" else "No se seleccionó ninguna foto"
    }

    fun messageShown() {
        _message.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileScreen(
    photo: Uri?,
    message: String?,
    onPhotoSelected: (Uri?) -> Unit,
    onMessageShown: () -> Unit,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        onPhotoSelected(uri)
    }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Perfil") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = "Foto de perfil",
                modifier = Modifier.size(120.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (photo != null) "Foto seleccionada" else "Sin foto de perfil",
                style = MaterialTheme.typography.titleMedium
            )
            if (photo != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = photo.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { pickImageLauncher.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Elegir foto")
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val profileVm: ProfileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeskResetTheme {
                Surface(Modifier.fillMaxSize()) { DeskResetApp(vm, profileVm) }
            }
        }
    }
}

@Composable
private fun DeskResetApp(vm: MainViewModel, profileVm: ProfileViewModel) {
    val context = LocalContext.current
    val state by vm.session.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val photo by profileVm.photo.collectAsStateWithLifecycle()
    val message by profileVm.message.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }

    val inAlarm = state.phase == Phase.ALARM_SENSORS || state.phase == Phase.ALARM_CAMERA

    BackHandler(enabled = inAlarm) { }
    val view = LocalView.current
    DisposableEffect(inAlarm) {
        view.keepScreenOn = inAlarm
        onDispose { view.keepScreenOn = false }
    }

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
                onSettings = { screen = Screen.SETTINGS },
                onProfile = { screen = Screen.PROFILE }
            )
        }
    }
}