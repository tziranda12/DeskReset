package com.deskreset.app.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/** Reglas de validacion de la pausa activa, sin dependencias de Android. */
object MovementRules {

    /** Avance de pasos entre 0 y 1. Si no se requieren pasos, se considera completo. */
    fun stepsFraction(steps: Int, required: Int): Float {
        if (required <= 0) return 1f
        return min(steps.coerceAtLeast(0) / required.toFloat(), 1f)
    }

    /** Avance de elevacion entre 0 y 1, usando el valor absoluto del cambio. */
    fun elevationFraction(deltaM: Float, thresholdM: Float): Float {
        if (thresholdM <= 0f) return 1f
        return min(abs(deltaM) / thresholdM, 1f)
    }

    /** Formato mm:ss del temporizador. */
    fun formatTime(totalSeconds: Int): String {
        val s = totalSeconds.coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
    }
}
