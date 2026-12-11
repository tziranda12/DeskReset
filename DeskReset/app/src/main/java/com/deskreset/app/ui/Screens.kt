package com.deskreset.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deskreset.app.data.Settings
import com.deskreset.app.domain.MovementRules
import com.deskreset.app.domain.Phase
import com.deskreset.app.domain.SessionState
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private fun fmt(s: Int) = MovementRules.formatTime(s)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: SessionState,
    settings: Settings,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSettings: () -> Unit,
    onProfile: () -> Unit
) {
    val working = state.phase == Phase.WORKING
    val total = if (settings.demoMode) 10 else settings.workMinutes * 60
    val shown = if (working) state.remainingSeconds else total
    val progress = if (working && state.totalSeconds > 0)
        state.remainingSeconds / state.totalSeconds.toFloat() else 1f

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("DeskReset") },
            actions = {
                IconButton(onClick = onProfile) { Icon(Icons.Default.AccountCircle, "Perfil") }
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Ajustes") }
            }
        )
    }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(260.dp),
                    strokeWidth = 12.dp
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(fmt(shown), fontSize = 56.sp, fontWeight = FontWeight.Bold)
                    Text(if (working) "En enfoque" else "Listo para empezar")
                }
            }
            Spacer(Modifier.height(32.dp))
            Text(
                "Pausas activas completadas: ${state.completedCycles}",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(24.dp))
            if (working) {
                OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth()) { Text("Cancelar sesión") }
            } else {
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("Iniciar sesión") }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Cuando termine el tiempo sonará la alarma. Solo se apaga si te levantas, caminas " +
                        "y confirmas el fin de tu pausa.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun SensorValidationScreen(state: SessionState, settings: Settings) {
    val m = state.movement
    val stepsFrac = MovementRules.stepsFraction(m.steps, settings.requiredSteps)
    val elevFrac = if (m.elevationReached) 1f
    else MovementRules.elevationFraction(m.elevationDeltaM, settings.elevationThresholdM)

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("⏰ ¡Hora de moverte!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Levántate de la silla, lleva el celular contigo y camina.", textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))

        ProgressRow(
            label = "Pasos: ${min(m.steps, settings.requiredSteps)} / ${settings.requiredSteps}",
            fraction = stepsFrac
        )
        Spacer(Modifier.height(20.dp))
        ProgressRow(
            label = if (m.hasBarometer)
                (if (m.elevationReached) "Te levantaste ✔" else "Levántate de la silla (barómetro)")
            else "Sin barómetro en este equipo: solo se validan pasos",
            fraction = elevFrac
        )
        Spacer(Modifier.height(32.dp))
        Text(
            "Paso 1 de 2 · Después podrás apagar la alarma desde pantalla.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ProgressRow(label: String, fraction: Float) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(10.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    initial: Settings,
    editable: Boolean,
    onSave: (Settings) -> Unit,
    onBack: () -> Unit,
    onPickTarget: () -> Unit
) {
    var s by remember(initial) { mutableStateOf(initial) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Ajustes") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") }
            }
        )
    }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!editable) {
                Text(
                    "Termina la sesión actual para cambiar los ajustes.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Text("Tiempo de enfoque: ${s.workMinutes} min", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = s.workMinutes.toFloat(),
                onValueChange = { s = s.copy(workMinutes = it.roundToInt()) },
                valueRange = 1f..60f, steps = 58, enabled = editable
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Modo demo (10 s de enfoque)", Modifier.weight(1f))
                Switch(checked = s.demoMode, onCheckedChange = { s = s.copy(demoMode = it) }, enabled = editable)
            }

            Text("Pasos requeridos: ${s.requiredSteps}", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = s.requiredSteps.toFloat(),
                onValueChange = { s = s.copy(requiredSteps = ((it / 5).roundToInt() * 5).coerceAtLeast(5)) },
                valueRange = 5f..100f, steps = 18, enabled = editable
            )

            Text(
                "Cambio de elevación (barómetro): %.1f m".format(s.elevationThresholdM),
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = s.elevationThresholdM,
                onValueChange = { s = s.copy(elevationThresholdM = (it * 10).roundToInt() / 10f) },
                valueRange = 0.1f..1.0f, steps = 8, enabled = editable
            )

            Button(
                onClick = { onSave(s); onBack() },
                enabled = editable,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar") }
        }
    }
}