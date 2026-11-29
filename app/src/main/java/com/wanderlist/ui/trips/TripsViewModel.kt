package com.wanderlist.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wanderlist.data.common.toAppError
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.model.Trip
import com.wanderlist.domain.repository.SettingsRepository
import com.wanderlist.domain.repository.TripRepository
import com.wanderlist.domain.usecase.TripNameError
import com.wanderlist.domain.usecase.ValidateTripInputUseCase
import com.wanderlist.ui.components.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** Stan formularza dodawania/edycji wycieczki. [id] = null oznacza nową wycieczkę. */
data class TripForm(
    val id: Long? = null,
    val name: String = "",
    val date: LocalDate? = null,
    val transportMode: TransportMode = TransportMode.DRIVING,
    val nameError: TripNameError? = null,
)

data class TripsUiState(
    val trips: UiState<List<Trip>> = UiState.Loading,
    val form: TripForm? = null,
    val tripToDelete: Trip? = null,
)

sealed interface TripsEvent {
    data class ShowError(val error: AppError) : TripsEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TripsViewModel @Inject constructor(
    private val repository: TripRepository,
    private val settingsRepository: SettingsRepository,
    private val validateTripInput: ValidateTripInputUseCase,
) : ViewModel() {

    private val reload = MutableStateFlow(0)
    private val form = MutableStateFlow<TripForm?>(null)
    private val tripToDelete = MutableStateFlow<Trip?>(null)
    private val events = Channel<TripsEvent>(Channel.BUFFERED)
    val eventFlow = events.receiveAsFlow()

    private val trips = reload.flatMapLatest {
        repository.observeTrips()
            .map<List<Trip>, UiState<List<Trip>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(it.toAppError())) }
    }

    val uiState: StateFlow<TripsUiState> =
        combine(trips, form, tripToDelete, ::TripsUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TripsUiState())

    fun retry() {
        reload.update { it + 1 }
    }

    /** Nowa wycieczka zaczyna z domyślnym środkiem transportu z ustawień. */
    fun onAddClick() {
        viewModelScope.launch {
            val mode = runCatching { settingsRepository.settings.first().defaultTransportMode }
                .getOrDefault(TransportMode.DRIVING)
            form.value = TripForm(transportMode = mode)
        }
    }

    fun onEditClick(trip: Trip) {
        form.value = TripForm(id = trip.id, name = trip.name, date = trip.date, transportMode = trip.transportMode)
    }

    fun onNameChange(name: String) = form.update { it?.copy(name = name, nameError = null) }

    fun onDateChange(date: LocalDate?) = form.update { it?.copy(date = date) }

    fun onModeChange(mode: TransportMode) = form.update { it?.copy(transportMode = mode) }

    fun onFormDismiss() {
        form.value = null
    }

    fun onSave() {
        val current = form.value ?: return
        val nameError = validateTripInput(current.name)
        if (nameError != null) {
            form.value = current.copy(nameError = nameError)
            return
        }
        viewModelScope.launch {
            val trip = Trip(
                id = current.id ?: 0,
                name = current.name.trim(),
                date = current.date,
                transportMode = current.transportMode,
            )
            val result = if (current.id == null) repository.addTrip(trip).map { } else repository.updateTrip(trip)
            result
                .onSuccess { form.value = null }
                .onFailure { events.send(TripsEvent.ShowError(it.toAppError())) }
        }
    }

    fun onDeleteRequest(trip: Trip) {
        tripToDelete.value = trip
    }

    fun onDeleteDismiss() {
        tripToDelete.value = null
    }

    fun onDeleteConfirm() {
        val trip = tripToDelete.value ?: return
        tripToDelete.value = null
        viewModelScope.launch {
            repository.deleteTrip(trip.id).onFailure { events.send(TripsEvent.ShowError(it.toAppError())) }
        }
    }
}
