package com.wanderlist.ui.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wanderlist.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LockState {
    /** Czytamy ustawienia – nic nie pokazujemy, żeby treść aplikacji nie mignęła przed blokadą. */
    data object Checking : LockState
    data object Unlocked : LockState

    /** Czekamy na uwierzytelnienie; [failed] = ostatnia próba się nie udała lub została anulowana. */
    data class Locked(val failed: Boolean = false) : LockState

    /** Blokada jest włączona, ale urządzenie nie ma już blokady ekranu ani biometrii. */
    data class CannotAuthenticate(val status: BiometricStatus) : LockState
}

/**
 * Blokada aplikacji przy starcie. Stan trzymamy w ViewModelu, więc obrót ekranu nie blokuje ponownie,
 * a nowy start procesu wymaga uwierzytelnienia od nowa.
 */
@HiltViewModel
class LockViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val availability: BiometricAvailability,
) : ViewModel() {
    private val _state = MutableStateFlow<LockState>(LockState.Checking)
    val state: StateFlow<LockState> = _state

    init {
        viewModelScope.launch {
            val enabled = runCatching { settingsRepository.settings.first().biometricLockEnabled }.getOrDefault(false)
            val status = availability.check()
            _state.value = when {
                !enabled -> LockState.Unlocked
                status != BiometricStatus.AVAILABLE -> LockState.CannotAuthenticate(status)
                else -> LockState.Locked()
            }
        }
    }

    fun onAuthenticated() {
        _state.value = LockState.Unlocked
    }

    fun onAuthenticationFailed() {
        _state.value = LockState.Locked(failed = true)
    }

    /** Wyjście awaryjne, gdy urządzenie straciło blokadę ekranu: wyłącza blokadę aplikacji. */
    fun disableLock() {
        viewModelScope.launch {
            runCatching { settingsRepository.setBiometricLockEnabled(false) }
            _state.value = LockState.Unlocked
        }
    }
}
