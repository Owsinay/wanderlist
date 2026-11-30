package com.wanderlist.ui.stats

import com.wanderlist.MainDispatcherRule
import com.wanderlist.data.fake.FakeCategoryRepository
import com.wanderlist.data.fake.FakePlaceRepository
import com.wanderlist.data.fake.FakeVisitRepository
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.PlaceStatus
import com.wanderlist.domain.model.Visit
import com.wanderlist.domain.repository.PlaceRepository
import com.wanderlist.domain.usecase.ComputeStatisticsUseCase
import com.wanderlist.ui.components.UiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class StatsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val places = FakePlaceRepository(
        initial = listOf(
            Place(id = 1, name = "Wawel", location = GeoPoint(50.0, 19.9), status = PlaceStatus.VISITED),
            Place(id = 2, name = "Rynek", location = GeoPoint(50.1, 19.9)),
        ),
    )
    private val visits = FakeVisitRepository()

    private fun TestScope.collect(vm: StatsViewModel): StatsViewModel {
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.uiState.collect {} }
        return vm
    }

    private fun create(placeRepository: PlaceRepository = places) =
        StatsViewModel(placeRepository, visits, FakeCategoryRepository(), ComputeStatisticsUseCase())

    private fun StatsViewModel.stats() = (uiState.value as UiState.Success).data

    @Test
    fun `computes statistics from repositories`() = runTest {
        val vm = collect(create())

        assertEquals(2, vm.stats().totalPlaces)
        assertEquals(1, vm.stats().visitedPlaces)
        assertEquals(50, vm.stats().completionPercent)
    }

    @Test
    fun `updates when a new visit is added`() = runTest {
        val vm = collect(create())
        assertEquals(0, vm.stats().totalVisits)

        visits.addVisit(Visit(placeId = 1, date = LocalDate.of(2026, 6, 1), rating = 5))

        assertEquals(1, vm.stats().totalVisits)
        assertEquals(5.0, vm.stats().averageRating!!, 0.0001)
    }

    @Test
    fun `data source failure gives error state and retry recovers`() = runTest {
        var failing = true
        val flaky = object : PlaceRepository by places {
            override fun observePlaces(): Flow<List<Place>> =
                if (failing) flow { throw IOException("db") } else places.observePlaces()
        }
        val vm = collect(create(flaky))
        assertTrue((vm.uiState.value as UiState.Error).error is AppError.Network)

        failing = false
        vm.retry()

        assertTrue(vm.uiState.value is UiState.Success)
    }
}
