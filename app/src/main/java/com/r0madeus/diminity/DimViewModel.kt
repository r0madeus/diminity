package com.r0madeus.diminity

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.r0madeus.diminity.data.AppThemeMode
import com.r0madeus.diminity.data.DimSettings
import com.r0madeus.diminity.data.DimSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DimViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DimSettingsRepository.getInstance(application)

    val settingsState: StateFlow<DimSettings?> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val isServiceRunning: StateFlow<Boolean> = DimOverlayService.isRunning

    private val _notificationPermissionMessage = MutableStateFlow<String?>(null)
    val notificationPermissionMessage: StateFlow<String?> = _notificationPermissionMessage.asStateFlow()

    private val _tileAddStatusMessage = MutableStateFlow<String?>(null)
    val tileAddStatusMessage: StateFlow<String?> = _tileAddStatusMessage.asStateFlow()

    fun setDimLevel(dimLevel: Float) {
        viewModelScope.launch {
            repository.setDimLevel(dimLevel)
        }
    }

    fun setBlueFilterLevel(blueFilterLevel: Float) {
        viewModelScope.launch {
            repository.setBlueFilterLevel(blueFilterLevel)
        }
    }

    fun setSettings(dimLevel: Float, blueFilterLevel: Float) {
        viewModelScope.launch {
            repository.setSettings(dimLevel, blueFilterLevel)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setNotificationPermissionMessage(message: String?) {
        _notificationPermissionMessage.value = message
    }

    fun setTileAddStatusMessage(message: String?) {
        _tileAddStatusMessage.value = message
    }
}
