package com.deskreset.app.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Phase { IDLE, WORKING, ALARM_SENSORS, ALARM_CAMERA }

/** Lecturas de los sensores durante la fase de validación física. */
data class MovementData(
    val steps: Int = 0,
    val elevationDeltaM: Float = 0f,
    val elevationReached: Boolean = false,
    val hasBarometer: Boolean = true
)

data class SessionState(
    val phase: Phase = Phase.IDLE,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val completedCycles: Int = 0,
    val movement: MovementData = MovementData()
)

/**
 * Fuente única de verdad del estado de la sesión.
 * El Service escribe aquí; los ViewModels/UI lo observan de forma reactiva.
 */
object DeskResetEngine {
    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun update(block: (SessionState) -> SessionState) = _state.update(block)
}
