package com.deskreset.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Settings(
    val workMinutes: Int = 25,
    val demoMode: Boolean = false,          // 10 s de trabajo, útil para presentar el proyecto
    val requiredSteps: Int = 20,
    val elevationThresholdM: Float = 0.3f,
    val targetValue: String = "Taza"        // Etiqueta del objeto a detectar en español
)

private val Context.dataStore by preferencesDataStore(name = "deskreset_settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val WORK = intPreferencesKey("work_minutes")
        val DEMO = booleanPreferencesKey("demo_mode")
        val STEPS = intPreferencesKey("required_steps")
        val ELEV = floatPreferencesKey("elevation_m")
        val VALUE = stringPreferencesKey("target_value")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        val d = Settings()
        Settings(
            workMinutes = p[Keys.WORK] ?: d.workMinutes,
            demoMode = p[Keys.DEMO] ?: d.demoMode,
            requiredSteps = p[Keys.STEPS] ?: d.requiredSteps,
            elevationThresholdM = p[Keys.ELEV] ?: d.elevationThresholdM,
            targetValue = p[Keys.VALUE]?.takeIf { it.isNotBlank() } ?: d.targetValue
        )
    }

    suspend fun save(s: Settings) {
        context.dataStore.edit { p ->
            p[Keys.WORK] = s.workMinutes
            p[Keys.DEMO] = s.demoMode
            p[Keys.STEPS] = s.requiredSteps
            p[Keys.ELEV] = s.elevationThresholdM
            p[Keys.VALUE] = s.targetValue.trim().ifBlank { "Taza" }
        }
    }
}