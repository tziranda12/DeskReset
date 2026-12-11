package com.deskreset.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MovementRulesTest {

    @Test
    fun pasos_a_la_mitad_dan_cincuenta_por_ciento() {
        assertEquals(0.5f, MovementRules.stepsFraction(10, 20), 0.001f)
    }

    @Test
    fun pasos_de_mas_no_superan_el_cien_por_ciento() {
        assertEquals(1f, MovementRules.stepsFraction(50, 20), 0.001f)
    }

    @Test
    fun pasos_negativos_no_dan_progreso_negativo() {
        assertEquals(0f, MovementRules.stepsFraction(-5, 20), 0.001f)
    }

    @Test
    fun sin_pasos_requeridos_se_considera_completo() {
        assertEquals(1f, MovementRules.stepsFraction(0, 0), 0.001f)
    }

    @Test
    fun elevacion_usa_valor_absoluto() {
        assertEquals(0.5f, MovementRules.elevationFraction(-0.25f, 0.5f), 0.001f)
    }

    @Test
    fun elevacion_mayor_al_umbral_se_limita_a_uno() {
        assertEquals(1f, MovementRules.elevationFraction(2f, 0.5f), 0.001f)
    }

    @Test
    fun umbral_de_elevacion_invalido_se_considera_completo() {
        assertEquals(1f, MovementRules.elevationFraction(0.1f, 0f), 0.001f)
    }

    @Test
    fun formato_de_tiempo_mm_ss() {
        assertEquals("00:00", MovementRules.formatTime(0))
        assertEquals("01:05", MovementRules.formatTime(65))
        assertEquals("60:00", MovementRules.formatTime(3600))
    }

    @Test
    fun formato_de_tiempo_negativo_se_trata_como_cero() {
        assertEquals("00:00", MovementRules.formatTime(-10))
    }
}
