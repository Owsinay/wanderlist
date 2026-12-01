package com.wanderlist.ui.planner

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.wanderlist.MainDispatcherRule
import com.wanderlist.data.fake.FakePlaceRepository
import com.wanderlist.data.fake.TestRouteRepository
import com.wanderlist.data.fake.TestSettingsRepository
import com.wanderlist.data.fake.TestTripRepository
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.model.Trip
import com.wanderlist.ui.components.formatDistance
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Walidacja planera od strony użytkownika: min. 2 punkty, wyznaczenie trasy, zmiana trybu. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlannerFlowTest {
    @get:Rule(order = 0)
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val wawel = Place(id = 1, name = "Wawel", location = GeoPoint(50.054, 19.935))
    private val rynek = Place(id = 2, name = "Rynek", location = GeoPoint(50.061, 19.937))

    private val places = FakePlaceRepository(initial = listOf(wawel, rynek))
    private val trips = TestTripRepository(
        places = places,
        trips = listOf(Trip(id = 7, name = "Kraków", transportMode = TransportMode.DRIVING)),
    )
    private val routes = TestRouteRepository()

    private val viewModel by lazy {
        PlannerViewModel(SavedStateHandle(mapOf("tripId" to 7L)), trips, places, routes, TestSettingsRepository())
    }

    private fun setContent() {
        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            PlannerContent(
                uiState = state,
                snackbarHostState = SnackbarHostState(),
                onBack = {},
                onRetryLoad = viewModel::retryLoad,
                onRetryRoute = viewModel::retryRoute,
                onModeChange = viewModel::setTransportMode,
                onOpenPicker = viewModel::openPicker,
                onClosePicker = viewModel::closePicker,
                onAddStop = viewModel::addStop,
                onRemoveStop = viewModel::removeStop,
                onMoveStop = viewModel::moveStop,
                routeMap = { _, _, _ -> },
            )
        }
    }

    @Test
    fun emptyTripAsksForAtLeastTwoPlaces() {
        setContent()

        composeRule.onNodeWithText("Potrzebne są co najmniej 2 miejsca, aby wyznaczyć trasę.").assertIsDisplayed()
        assertEquals(0, routes.requests.size)
    }

    @Test
    fun routeAppearsOnlyAfterSecondStopIsAdded() {
        setContent()

        viewModel.addStop(1)
        composeRule.onNodeWithText("Potrzebne są co najmniej 2 miejsca, aby wyznaczyć trasę.").assertIsDisplayed()
        assertEquals(0, routes.requests.size)

        viewModel.addStop(2)

        composeRule.onNodeWithText(formatDistance(1_000.0, DistanceUnit.KILOMETERS)).assertIsDisplayed()
        assertEquals(1, routes.requests.size)
        assertEquals(listOf(wawel.location, rynek.location), routes.requests.single().first)
    }

    @Test
    fun removingStopBelowTwoPointsHidesRoute() {
        trips.tripPlaces.value = mapOf(7L to listOf(1L, 2L))
        setContent()
        composeRule.onNodeWithText(formatDistance(1_000.0, DistanceUnit.KILOMETERS)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Usuń „Rynek” z trasy").performClick()

        composeRule.onNodeWithText("Potrzebne są co najmniej 2 miejsca, aby wyznaczyć trasę.").assertIsDisplayed()
    }

    @Test
    fun changingTransportModeRequestsRouteForNewMode() {
        trips.tripPlaces.value = mapOf(7L to listOf(1L, 2L))
        setContent()

        composeRule.onNodeWithText("Pieszo").performClick()

        assertEquals(TransportMode.WALKING, routes.requests.last().second)
        assertEquals(TransportMode.WALKING, trips.trips.value.single().transportMode)
    }
}
