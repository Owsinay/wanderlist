package com.wanderlist.ui.planner

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.Route
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.model.Trip
import com.wanderlist.domain.model.TripDetails
import com.wanderlist.ui.components.formatDistance
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlannerScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val wawel = Place(id = 1, name = "Wawel", location = GeoPoint(50.054, 19.935))
    private val rynek = Place(id = 2, name = "Rynek", location = GeoPoint(50.061, 19.937))
    private val trip = Trip(id = 7, name = "Kraków", transportMode = TransportMode.DRIVING)

    private var picked: Long? = null
    private var mode: TransportMode? = null
    private var removed: Long? = null

    private fun setContent(state: PlannerUiState) {
        composeRule.setContent {
            PlannerContent(
                uiState = state,
                snackbarHostState = SnackbarHostState(),
                onBack = {},
                onRetryLoad = {},
                onRetryRoute = {},
                onModeChange = { mode = it },
                onOpenPicker = {},
                onClosePicker = {},
                onAddStop = { picked = it },
                onRemoveStop = { removed = it },
                onMoveStop = { _, _ -> },
                routeMap = { _, _, _ -> },
            )
        }
    }

    private fun loaded(vararg stops: Place) = TripLoadState.Loaded(TripDetails(trip, stops.toList()))

    @Test
    fun showsMinimumStopsHintWithOneStop() {
        setContent(PlannerUiState(trip = loaded(wawel), route = RouteState.NeedsMorePoints))

        composeRule.onNodeWithText("Potrzebne są co najmniej 2 miejsca, aby wyznaczyć trasę.").assertIsDisplayed()
        composeRule.onNodeWithText("Przystanki (1)").assertIsDisplayed()
    }

    @Test
    fun showsDistanceAndDurationOfRoute() {
        val route = Route(listOf(wawel.location, rynek.location), 12_300.0, 65 * 60.0, TransportMode.DRIVING)
        setContent(PlannerUiState(trip = loaded(wawel, rynek), route = RouteState.Ready(route)))

        composeRule.onNodeWithText(formatDistance(12_300.0, DistanceUnit.KILOMETERS)).assertIsDisplayed()
        composeRule.onNodeWithText("1 h 05 min").assertIsDisplayed()
    }

    @Test
    fun showsOfflineBannerForCachedRoute() {
        val route = Route(listOf(wawel.location, rynek.location), 1_000.0, 60.0, TransportMode.DRIVING, isFromCache = true)
        setContent(
            PlannerUiState(trip = loaded(wawel, rynek), route = RouteState.Ready(route), distanceUnit = DistanceUnit.KILOMETERS),
        )

        composeRule.onNodeWithText("Brak internetu – pokazano ostatnio zapisaną trasę.").assertIsDisplayed()
    }

    @Test
    fun showsRouteNotFoundMessage() {
        setContent(PlannerUiState(trip = loaded(wawel, rynek), route = RouteState.Failed(AppError.NotFound())))

        composeRule.onNodeWithText("Nie udało się wyznaczyć trasy", substring = true).assertIsDisplayed()
    }

    @Test
    fun selectingTransportModeCallsCallback() {
        setContent(PlannerUiState(trip = loaded(wawel)))

        composeRule.onNodeWithText("Rower").performClick()

        assertEquals(TransportMode.CYCLING, mode)
    }

    @Test
    fun removingStopCallsCallback() {
        setContent(PlannerUiState(trip = loaded(wawel, rynek)))

        composeRule.onNodeWithContentDescription("Usuń „Rynek” z trasy").performClick()

        assertEquals(2L, removed)
    }

    @Test
    fun pickerListsAvailablePlacesAndPicksOne() {
        setContent(PlannerUiState(trip = loaded(wawel), availablePlaces = listOf(rynek), isPickerOpen = true))

        composeRule.onNodeWithText("Rynek").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Dodaj miejsce").performClick()

        assertEquals(2L, picked)
    }

    @Test
    fun missingTripShowsNotFound() {
        setContent(PlannerUiState(trip = TripLoadState.Failed(AppError.NotFound())))

        composeRule.onNodeWithText("Nie znaleziono danych.").assertIsDisplayed()
    }
}
