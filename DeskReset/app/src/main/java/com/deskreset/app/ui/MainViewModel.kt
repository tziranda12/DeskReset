package com.deskreset.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deskreset.app.data.Settings
import com.deskreset.app.data.SettingsRepository
import com.deskreset.app.domain.DeskResetEngine
import com.deskreset.app.service.TimerService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepository(app)

    val session = DeskResetEngine.state
    val settings: StateFlow<Settings> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    fun startSession() = TimerService.start(getApplication())
    fun stopSession() = TimerService.stop(getApplication())
    fun saveSettings(s: Settings) { viewModelScope.launch { repo.save(s) } }
}
