package com.wanderlist.ui.planner

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wanderlist.data.common.toAppError
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.Route
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.model.Trip
import com.wanderlist.domain.model.TripDetails
import com.wanderlist.domain.repository.PlaceRepository
import com.wanderlist.domain.repository.RouteRepository
import com.wanderlist.domain.repository.SettingsRepository
import com.wanderlist.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Stan wyznaczania trasy dla aktualnej listy przystanków. */
sealed interface RouteState {
    /** Mniej niż 2 przystanki – trasy nie da się wyznaczyć. */
    data object NeedsMorePoints : RouteState
    data object Loading : RouteState
    data class Ready(val route: Route) : RouteState
    data class Failed(val error: AppError) : RouteState
}

/** Wczytana wycieczka albo błąd jej wczytania. */
sealed interface TripLoadState {
    data object Loading : TripLoadState
    data class Loaded(val details: TripDetails) : TripLoadState
    data class Failed(val error: AppError) : TripLoadState
}

data class PlannerUiState(
    val trip: TripLoadState = TripLoadState.Loading,
    val route: RouteState = RouteState.NeedsMorePoints,
    /** Miejsca, których jeszcze nie ma w trasie – do wyboru w dialogu. */
    val availablePlaces: List<Place> = emptyList(),
    val distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
    val isPickerOpen: Boolean = false,
) {
    val stops: List<Place> get() = (trip as? TripLoadState.Loaded)?.details?.places.orEmpty()
}

sealed interface PlannerEvent {
    data class ShowError(val error: AppError) : PlannerEvent
}

/**
 * Planer trasy wycieczki. Kolejność przystanków jest zapisywana w Room przy każdej zmianie, a trasa
 * jest wyznaczana ponownie, gdy zmienią się przystanki albo tryb transportu (poprzednie zapytanie jest anulowane).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlannerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tripRepository: TripRepository,
    placeRepository: PlaceRepository,
    private val routeRepository: RouteRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {
    val tripId: Long = savedStateHandle.get<Long>("tripId") ?: 0L

    private val events = Channel<PlannerEvent>(Channel.BUFFERED)
    val eventFlow: Flow<PlannerEvent> = events.receiveAsFlow()

    private val reload = MutableStateFlow(0)
    private val routeRetry = MutableStateFlow(0)
    private val isPickerOpen = MutableStateFlow(false)

    private val tripState: Flow<TripLoadState> = reload
        .transformLatest {
            emit(TripLoadState.Loading)
            tripRepository.observeTripDetails(tripId)
                .map { details -> details?.let(TripLoadState::Loaded) ?: TripLoadState.Failed(AppError.NotFound()) }
                .catch { emit(TripLoadState.Failed(it.toAppError())) }
                .collect { emit(it) }
        }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    private val routeState: Flow<RouteState> =
        combine(
            tripState.filterIsInstance<TripLoadState.Loaded>()
                .map { RouteRequest(it.details.places.map(Place::location), it.details.trip.transportMode) }
                .distinctUntilChanged(),
            routeRetry,
        ) { request, _ -> request }
            .transformLatest { request ->
                if (request.points.size < MIN_STOPS) {
                    emit(RouteState.NeedsMorePoints)
                    return@transformLatest
                }
                emit(RouteState.Loading)
                val result = routeRepository.getRoute(request.points, request.mode)
                emit(result.fold({ RouteState.Ready(it) }, { RouteState.Failed(it.toAppError()) }))
            }
            .onStart { emit(RouteState.NeedsMorePoints) }

    private val availablePlaces: Flow<List<Place>> =
        combine(placeRepository.observePlaces().catch { emit(emptyList()) }, tripState) { places, trip ->
            val inTrip = (trip as? TripLoadState.Loaded)?.details?.places.orEmpty().map { it.id }.toSet()
            places.filterNot { it.id in inTrip }.sortedBy { it.name.lowercase() }
        }

    private val distanceUnit: Flow<DistanceUnit> = settingsRepository.settings
        .map { it.distanceUnit }
        .catch { emit(DistanceUnit.KILOMETERS) }

    val uiState: StateFlow<PlannerUiState> =
        combine(tripState, routeState, availablePlaces, distanceUnit, isPickerOpen) { trip, route, available, unit, picker ->
            PlannerUiState(trip, route, available, unit, picker)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlannerUiState())

    fun retryLoad() = reload.update { it + 1 }

    fun retryRoute() = routeRetry.update { it + 1 }

    fun openPicker() {
        isPickerOpen.value = true
    }

    fun closePicker() {
        isPickerOpen.value = false
    }

    fun addStop(placeId: Long) {
        isPickerOpen.value = false
        val ids = currentStopIds() ?: return
        if (placeId in ids) return
        saveOrder(ids + placeId)
    }

    fun removeStop(placeId: Long) {
        val ids = currentStopIds() ?: return
        saveOrder(ids - placeId)
    }

    /** Przesuwa przystanek z pozycji [from] na [to] (przeciąganie lub akcje dostępności). */
    fun moveStop(from: Int, to: Int) {
        val ids = currentStopIds()?.toMutableList() ?: return
        if (from !in ids.indices || to !in ids.indices || from == to) return
        ids.add(to, ids.removeAt(from))
        saveOrder(ids)
    }

    fun setTransportMode(mode: TransportMode) {
        val trip = currentTrip() ?: return
        if (trip.transportMode == mode) return
        viewModelScope.launch {
            tripRepository.updateTrip(trip.copy(transportMode = mode))
                .onFailure { events.send(PlannerEvent.ShowError(it.toAppError())) }
        }
    }

    private fun saveOrder(placeIds: List<Long>) {
        viewModelScope.launch {
            tripRepository.setTripPlaces(tripId, placeIds)
                .onFailure { events.send(PlannerEvent.ShowError(it.toAppError())) }
        }
    }

    private fun currentDetails(): TripDetails? = (uiState.value.trip as? TripLoadState.Loaded)?.details

    private fun currentTrip(): Trip? = currentDetails()?.trip

    private fun currentStopIds(): List<Long>? = currentDetails()?.places?.map { it.id }

    private data class RouteRequest(val points: List<GeoPoint>, val mode: TransportMode)

    companion object {
        const val MIN_STOPS = 2
    }
}
