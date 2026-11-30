package com.wanderlist.ui.trips

import com.wanderlist.data.fake.TestSettingsRepository
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.model.Trip
import com.wanderlist.domain.model.TripDetails
import com.wanderlist.domain.repository.TripRepository
import com.wanderlist.domain.usecase.TripNameError
import com.wanderlist.domain.usecase.ValidateTripInputUseCase
import com.wanderlist.ui.components.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TripsViewModelTest {
    private class InMemoryTrips : TripRepository {
        val trips = MutableStateFlow<List<Trip>>(emptyList())
        var failWrites: AppError? = null
        var failObserve = false
        private var nextId = 1L

        override fun observeTrips(): Flow<List<Trip>> =
            if (failObserve) flow { throw IOException("db") } else trips

        override fun observeTripDetails(id: Long): Flow<TripDetails?> = error("nieużywane")

        override suspend fun addTrip(trip: Trip): Result<Long> {
            failWrites?.let { return Result.failure(it) }
            val id = nextId++
            trips.update { it + trip.copy(id = id) }
            return Result.success(id)
        }

        override suspend fun updateTrip(trip: Trip): Result<Unit> {
            failWrites?.let { return Result.failure(it) }
            trips.update { list -> list.map { if (it.id == trip.id) trip else it } }
            return Result.success(Unit)
        }

        override suspend fun deleteTrip(id: Long): Result<Unit> {
            failWrites?.let { return Result.failure(it) }
            trips.update { list -> list.filterNot { it.id == id } }
            return Result.success(Unit)
        }

        override suspend fun setTripPlaces(tripId: Long, placeIds: List<Long>): Result<Unit> = Result.success(Unit)
    }

    private lateinit var repository: InMemoryTrips

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = InMemoryTrips()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val settings = TestSettingsRepository()

    private fun viewModel() = TripsViewModel(repository, settings, ValidateTripInputUseCase())

    private fun TripsViewModel.trips(): List<Trip> = (uiState.value.trips as UiState.Success).data

    @Test
    fun `empty repository gives empty success state`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertTrue(vm.trips().isEmpty())
    }

    @Test
    fun `new trip form starts with default transport mode from settings`() = runTest {
        settings.setDefaultTransportMode(TransportMode.WALKING)
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onAddClick()

        assertEquals(TransportMode.WALKING, vm.uiState.value.form?.transportMode)
    }

    @Test
    fun `saving valid form adds trip and closes form`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onAddClick()
        vm.onNameChange("  Gdańsk ")
        vm.onDateChange(LocalDate.of(2026, 8, 15))
        vm.onModeChange(TransportMode.CYCLING)
        vm.onSave()

        val trip = vm.trips().single()
        assertEquals("Gdańsk", trip.name)
        assertEquals(LocalDate.of(2026, 8, 15), trip.date)
        assertEquals(TransportMode.CYCLING, trip.transportMode)
        assertNull(vm.uiState.value.form)
    }

    @Test
    fun `empty name keeps form open with error and saves nothing`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onAddClick()
        vm.onSave()

        assertEquals(TripNameError.EMPTY, vm.uiState.value.form?.nameError)
        assertTrue(vm.trips().isEmpty())
    }

    @Test
    fun `typing clears name error`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.onAddClick()
        vm.onSave()

        vm.onNameChange("K")

        assertNull(vm.uiState.value.form?.nameError)
    }

    @Test
    fun `editing prefills form and updates trip`() = runTest {
        repository.addTrip(Trip(name = "Stara", transportMode = TransportMode.WALKING))
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onEditClick(vm.trips().single())
        assertEquals("Stara", vm.uiState.value.form?.name)
        vm.onNameChange("Nowa")
        vm.onSave()

        assertEquals("Nowa", vm.trips().single().name)
        assertEquals(TransportMode.WALKING, vm.trips().single().transportMode)
    }

    @Test
    fun `delete requires confirmation`() = runTest {
        repository.addTrip(Trip(name = "A"))
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        val trip = vm.trips().single()

        vm.onDeleteRequest(trip)
        assertEquals(trip, vm.uiState.value.tripToDelete)
        assertEquals(1, vm.trips().size)

        vm.onDeleteConfirm()
        assertTrue(vm.trips().isEmpty())
        assertNull(vm.uiState.value.tripToDelete)
    }

    @Test
    fun `dismissing delete dialog keeps trip`() = runTest {
        repository.addTrip(Trip(name = "A"))
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onDeleteRequest(vm.trips().single())
        vm.onDeleteDismiss()

        assertNull(vm.uiState.value.tripToDelete)
        assertEquals(1, vm.trips().size)
    }

    @Test
    fun `write failure emits error event and keeps form open`() = runTest {
        repository.failWrites = AppError.Database()
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        val events = mutableListOf<TripsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.eventFlow.collect { events += it } }

        vm.onAddClick()
        vm.onNameChange("A")
        vm.onSave()

        assertTrue((events.single() as TripsEvent.ShowError).error is AppError.Database)
        assertTrue(vm.uiState.value.form != null)
    }

    @Test
    fun `observe failure gives error state and retry recovers`() = runTest {
        repository.failObserve = true
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertTrue((vm.uiState.value.trips as UiState.Error).error is AppError.Network)

        repository.failObserve = false
        vm.retry()

        assertTrue(vm.uiState.value.trips is UiState.Success)
    }
}
