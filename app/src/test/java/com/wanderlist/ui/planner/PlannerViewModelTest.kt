package com.wanderlist.ui.planner

import androidx.lifecycle.SavedStateHandle
import com.wanderlist.MainDispatcherRule
import com.wanderlist.data.fake.FakePlaceRepository
import com.wanderlist.data.fake.TestRouteRepository
import com.wanderlist.data.fake.TestSettingsRepository
import com.wanderlist.data.fake.TestTripRepository
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.AppSettings
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.model.Trip
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlannerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val wawel = Place(id = 1, name = "Wawel", location = GeoPoint(50.054, 19.935))
    private val rynek = Place(id = 2, name = "Rynek", location = GeoPoint(50.061, 19.937))
    private val kazimierz = Place(id = 3, name = "Kazimierz", location = GeoPoint(50.051, 19.944))

    private val places = FakePlaceRepository(initial = listOf(wawel, rynek, kazimierz))
    private val trips = TestTripRepository(
        places = places,
        trips = listOf(Trip(id = 7, name = "Kraków", transportMode = TransportMode.WALKING)),
        tripPlaces = mapOf(7L to listOf(1L)),
    )
    private val routes = TestRouteRepository()
    private val settings = TestSettingsRepository(AppSettings(distanceUnit = DistanceUnit.MILES))
    private var tripId = 7L

    // Tworzony leniwie, czyli już po podmianie Dispatchers.Main przez regułę.
    private val viewModel by lazy {
        PlannerViewModel(SavedStateHandle(mapOf("tripId" to tripId)), trips, places, routes, settings)
    }

    private fun TestScope.start(): PlannerViewModel {
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val PlannerViewModel.state get() = uiState.value

    @Test
    fun `loads trip with stops, available places and distance unit`() = runTest {
        val vm = start()

        assertTrue(vm.state.trip is TripLoadState.Loaded)
        assertEquals(listOf("Wawel"), vm.state.stops.map { it.name })
        assertEquals(listOf("Kazimierz", "Rynek"), vm.state.availablePlaces.map { it.name })
        assertEquals(DistanceUnit.MILES, vm.state.distanceUnit)
    }

    @Test
    fun `single stop needs more points and does not call the api`() = runTest {
        val vm = start()

        assertEquals(RouteState.NeedsMorePoints, vm.state.route)
        assertTrue(routes.requests.isEmpty())
    }

    @Test
    fun `adding second stop saves order and computes route with trip mode`() = runTest {
        val vm = start()

        vm.addStop(2)

        assertEquals(listOf(1L, 2L), trips.tripPlaces.value[7])
        val route = (vm.state.route as RouteState.Ready).route
        assertEquals(listOf(wawel.location, rynek.location), route.points)
        assertEquals(TransportMode.WALKING, routes.requests.last().second)
        assertEquals(listOf("Kazimierz"), vm.state.availablePlaces.map { it.name })
    }

    @Test
    fun `adding a stop closes the picker`() = runTest {
        val vm = start()
        vm.openPicker()
        assertTrue(vm.state.isPickerOpen)

        vm.addStop(3)

        assertFalse(vm.state.isPickerOpen)
    }

    @Test
    fun `adding a stop that is already in the trip is ignored`() = runTest {
        val vm = start()

        vm.addStop(1)

        assertEquals(listOf(1L), trips.tripPlaces.value[7])
    }

    @Test
    fun `removing a stop below two points clears the route`() = runTest {
        trips.tripPlaces.value = mapOf(7L to listOf(1L, 2L))
        val vm = start()
        assertTrue(vm.state.route is RouteState.Ready)

        vm.removeStop(2)

        assertEquals(listOf(1L), trips.tripPlaces.value[7])
        assertEquals(RouteState.NeedsMorePoints, vm.state.route)
    }

    @Test
    fun `moving a stop reorders and recomputes route in new order`() = runTest {
        trips.tripPlaces.value = mapOf(7L to listOf(1L, 2L, 3L))
        val vm = start()

        vm.moveStop(from = 2, to = 0)

        assertEquals(listOf(3L, 1L, 2L), trips.tripPlaces.value[7])
        assertEquals(listOf(kazimierz.location, wawel.location, rynek.location), routes.requests.last().first)
    }

    @Test
    fun `invalid move is ignored`() = runTest {
        trips.tripPlaces.value = mapOf(7L to listOf(1L, 2L))
        val vm = start()

        vm.moveStop(from = 0, to = 5)

        assertEquals(listOf(1L, 2L), trips.tripPlaces.value[7])
    }

    @Test
    fun `changing transport mode updates trip and route request`() = runTest {
        trips.tripPlaces.value = mapOf(7L to listOf(1L, 2L))
        val vm = start()

        vm.setTransportMode(TransportMode.CYCLING)

        assertEquals(TransportMode.CYCLING, trips.trips.value.single().transportMode)
        assertEquals(TransportMode.CYCLING, routes.requests.last().second)
    }

    @Test
    fun `route error is shown and retry recomputes`() = runTest {
        trips.tripPlaces.value = mapOf(7L to listOf(1L, 2L))
        routes.result = { _, _ -> Result.failure(AppError.NotFound()) }
        val vm = start()
        assertTrue((vm.state.route as RouteState.Failed).error is AppError.NotFound)

        routes.result = null
        vm.retryRoute()

        assertTrue(vm.state.route is RouteState.Ready)
    }

    @Test
    fun `cached route is passed through as ready`() = runTest {
        trips.tripPlaces.value = mapOf(7L to listOf(1L, 2L))
        routes.result = { points, mode -> Result.success(com.wanderlist.domain.model.Route(points, 5.0, 6.0, mode, isFromCache = true)) }
        val vm = start()

        assertTrue((vm.state.route as RouteState.Ready).route.isFromCache)
    }

    @Test
    fun `missing trip is NotFound`() = runTest {
        tripId = 99
        val vm = start()

        assertTrue((vm.state.trip as TripLoadState.Failed).error is AppError.NotFound)
    }

    @Test
    fun `failed save emits error event`() = runTest {
        trips.writeError = AppError.Database()
        val vm = start()
        val events = mutableListOf<PlannerEvent>()
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.eventFlow.collect { events += it } }

        vm.addStop(2)

        assertTrue((events.single() as PlannerEvent.ShowError).error is AppError.Database)
        assertEquals(listOf(1L), trips.tripPlaces.value[7])
    }
}
