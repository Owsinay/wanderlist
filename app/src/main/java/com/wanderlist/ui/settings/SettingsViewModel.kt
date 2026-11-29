package com.wanderlist.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wanderlist.data.common.toAppError
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.AppSettings
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.ThemeMode
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.repository.SettingsRepository
import com.wanderlist.ui.components.UiState
import com.wanderlist.ui.lock.BiometricAvailability
import com.wanderlist.ui.lock.BiometricStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

sealed interface SettingsEvent {
    data class ShowError(val error: AppError) : SettingsEvent

    /** Nie można włączyć blokady, bo urządzenie nie ma biometrii ani blokady ekranu. */
    data class BiometricUnavailable(val status: BiometricStatus) : SettingsEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val availability: BiometricAvailability,
) : ViewModel() {
    private val reload = MutableStateFlow(0)
    private val events = Channel<SettingsEvent>(Channel.BUFFERED)
    val eventFlow: Flow<SettingsEvent> = events.receiveAsFlow()

    val uiState: StateFlow<UiState<AppSettings>> = reload
        .flatMapLatest {
            repository.settings
                .map<AppSettings, UiState<AppSettings>> { UiState.Success(it) }
                .catch { emit(UiState.Error(it.toAppError())) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun retry() = reload.update { it + 1 }

    fun onThemeChange(mode: ThemeMode) = save { repository.setThemeMode(mode) }

    fun onDistanceUnitChange(unit: DistanceUnit) = save { repository.setDistanceUnit(unit) }

    fun onTransportModeChange(mode: TransportMode) = save { repository.setDefaultTransportMode(mode) }

    fun onBiometricLockChange(enabled: Boolean) {
        if (enabled) {
            val status = availability.check()
            if (status != BiometricStatus.AVAILABLE) {
                viewModelScope.launch { events.send(SettingsEvent.BiometricUnavailable(status)) }
                return
            }
        }
        save { repository.setBiometricLockEnabled(enabled) }
    }

    private fun save(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                events.send(SettingsEvent.ShowError(e.toAppError()))
            }
        }
    }
}
