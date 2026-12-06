package com.deskreset.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.deskreset.app.data.Settings
import com.deskreset.app.service.TimerService
import com.deskreset.app.vision.ObjectLabelMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Valida que el objeto configurado en español se vea en varios fotogramas seguidos antes de apagar la alarma. */
class CameraViewModel(app: Application) : AndroidViewModel(app) {

    private val _detected = MutableStateFlow<List<String>>(emptyList())
    val detected: StateFlow<List<String>> = _detected.asStateFlow()

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress.asStateFlow()

    private var consecutive = 0

    fun onDetections(items: List<String>, settings: Settings, verifying: Boolean) {
        _detected.value = items.distinct()
        if (!verifying) return

        if (matches(items, settings)) {
            consecutive++
            _progress.value = consecutive
            if (consecutive >= REQUIRED_FRAMES) {
                consecutive = 0
                TimerService.verifyTarget(getApplication())
            }
        } else {
            consecutive = 0
            _progress.value = 0
        }
    }

    private fun matches(items: List<String>, s: Settings): Boolean {
        val target = s.targetValue.ifBlank { "Taza" }
        return items.any { detectedItem ->
            ObjectLabelMapper.matchesTarget(
                detectedLabel = detectedItem,
                userTargetSpanish = target
            )
        }
    }

    companion object {
        const val REQUIRED_FRAMES = 3
    }
}