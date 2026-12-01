package com.wanderlist.ui.trips

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.wanderlist.MainDispatcherRule
import com.wanderlist.data.fake.FakePlaceRepository
import com.wanderlist.data.fake.TestSettingsRepository
import com.wanderlist.data.fake.TestTripRepository
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.model.Trip
import com.wanderlist.domain.usecase.ValidateTripInputUseCase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Test UI całego przepływu CRUD wycieczki: prawdziwy [TripsViewModel] + [TripsContent], repozytorium w pamięci. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TripsFlowTest {
    @get:Rule(order = 0)
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val repository = TestTripRepository(places = FakePlaceRepository(initial = emptyList()))

    private val viewModel by lazy {
        TripsViewModel(repository, TestSettingsRepository(), ValidateTripInputUseCase())
    }

    private fun setContent() {
        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            TripsContent(
                uiState = state,
                snackbarHostState = SnackbarHostState(),
                onTripClick = {},
                onSettingsClick = {},
                onAddClick = viewModel::onAddClick,
                onEditClick = viewModel::onEditClick,
                onDeleteRequest = viewModel::onDeleteRequest,
                onRetry = viewModel::retry,
                onNameChange = viewModel::onNameChange,
                onDateChange = viewModel::onDateChange,
                onModeChange = viewModel::onModeChange,
                onSave = viewModel::onSave,
                onFormDismiss = viewModel::onFormDismiss,
                onDeleteConfirm = viewModel::onDeleteConfirm,
                onDeleteDismiss = viewModel::onDeleteDismiss,
            )
        }
    }

    @Test
    fun emptyListShowsHint() {
        setContent()

        composeRule.onNodeWithText("Brak wycieczek").assertIsDisplayed()
    }

    @Test
    fun addingTripShowsItOnTheList() {
        setContent()

        composeRule.onNodeWithContentDescription("Dodaj wycieczkę").performClick()
        composeRule.onNodeWithText("Nazwa").performTextInput("Weekend w Krakowie")
        composeRule.onNodeWithText("Rower").performClick()
        composeRule.onNodeWithText("Zapisz").performClick()

        composeRule.onNodeWithText("Weekend w Krakowie").assertIsDisplayed()
        composeRule.onNodeWithText("Bez daty").assertIsDisplayed()
        assertEquals(TransportMode.CYCLING, repository.trips.value.single().transportMode)
    }

    @Test
    fun emptyNameShowsValidationErrorAndKeepsDialogOpen() {
        setContent()

        composeRule.onNodeWithContentDescription("Dodaj wycieczkę").performClick()
        composeRule.onNodeWithText("Zapisz").performClick()

        composeRule.onNodeWithText("Podaj nazwę wycieczki.").assertIsDisplayed()
        composeRule.onNodeWithText("Nowa wycieczka").assertIsDisplayed()
        assertEquals(0, repository.trips.value.size)
    }

    @Test
    fun tooLongNameShowsValidationError() {
        setContent()

        composeRule.onNodeWithContentDescription("Dodaj wycieczkę").performClick()
        composeRule.onNodeWithText("Nazwa").performTextInput("x".repeat(ValidateTripInputUseCase.MAX_NAME_LENGTH + 1))
        composeRule.onNodeWithText("Zapisz").performClick()

        composeRule.onNodeWithText("Nazwa jest zbyt długa. Limit: ${ValidateTripInputUseCase.MAX_NAME_LENGTH}.")
            .assertIsDisplayed()
    }

    @Test
    fun editingTripChangesItsName() {
        repository.trips.value = listOf(Trip(id = 1, name = "Stara nazwa"))
        setContent()

        composeRule.onNodeWithContentDescription("Edytuj wycieczkę").performClick()
        composeRule.onNodeWithText("Edycja wycieczki").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("Nowa nazwa")
        composeRule.onNodeWithText("Zapisz").performClick()

        assertEquals("Nowa nazwa", repository.trips.value.single().name)
        composeRule.onNodeWithText("Nowa nazwa").assertIsDisplayed()
    }

    @Test
    fun deleteAsksForConfirmationAndRemovesTrip() {
        repository.trips.value = listOf(Trip(id = 1, name = "Do usunięcia"))
        setContent()

        composeRule.onNodeWithContentDescription("Usuń wycieczkę").performClick()
        composeRule.onNodeWithText("Usunąć wycieczkę?").assertIsDisplayed()
        composeRule.onNodeWithText("Usuń").performClick()

        composeRule.onNodeWithText("Brak wycieczek").assertIsDisplayed()
        assertEquals(0, repository.trips.value.size)
    }

    @Test
    fun cancellingDeleteKeepsTrip() {
        repository.trips.value = listOf(Trip(id = 1, name = "Zostaje"))
        setContent()

        composeRule.onNodeWithContentDescription("Usuń wycieczkę").performClick()
        composeRule.onNodeWithText("Anuluj").performClick()

        composeRule.onNodeWithText("Zostaje").assertIsDisplayed()
        assertEquals(1, repository.trips.value.size)
    }
}
