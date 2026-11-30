package com.wanderlist.ui.stats

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.Category
import com.wanderlist.domain.model.CategoryStatistics
import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.RecentVisit
import com.wanderlist.domain.model.Statistics
import com.wanderlist.domain.model.Visit
import com.wanderlist.ui.components.UiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StatsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var retried = false

    private fun setContent(state: UiState<Statistics>) {
        composeRule.setContent { StatsContent(state, onSettingsClick = {}, onRetry = { retried = true }) }
    }

    private val sample = Statistics(
        totalPlaces = 4,
        visitedPlaces = 3,
        totalVisits = 2,
        averageRating = 4.5,
        visitedCategories = listOf(
            CategoryStatistics(Category(1, "Natura", "nature", 0xFF43A047), visitedPlaces = 2, totalPlaces = 3),
            CategoryStatistics(null, visitedPlaces = 1, totalPlaces = 1),
        ),
        recentVisits = listOf(
            RecentVisit(Visit(id = 1, placeId = 1, date = LocalDate.of(2026, 6, 1), rating = 5), "Morskie Oko"),
        ),
    )

    @Test
    fun showsProgressAndCounters() {
        setContent(UiState.Success(sample))

        composeRule.onNodeWithContentDescription("Zrealizowano 75% listy").assertIsDisplayed()
        composeRule.onNodeWithText("Odwiedzone miejsca: 3 z 4").assertIsDisplayed()
        composeRule.onNodeWithText("Do odwiedzenia").assertIsDisplayed()
    }

    @Test
    fun showsVisitedCategoriesAndRecentVisits() {
        setContent(UiState.Success(sample))

        composeRule.onNodeWithText("Natura").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("2 z 3").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Bez kategorii").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Morskie Oko").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ocena: 5 z 5").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun showsPlaceholdersWhenNoCategoriesOrVisits() {
        setContent(
            UiState.Success(sample.copy(visitedCategories = emptyList(), recentVisits = emptyList(), averageRating = null)),
        )

        composeRule.onNodeWithText("Brak odwiedzonych kategorii.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Nie ma jeszcze żadnych odwiedzin.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun showsEmptyStateWithoutPlaces() {
        setContent(UiState.Success(Statistics(0, 0, 0, null, emptyList(), emptyList())))

        composeRule.onNodeWithText("Brak danych do podsumowania").assertIsDisplayed()
    }

    @Test
    fun errorStateOffersRetry() {
        setContent(UiState.Error(AppError.Database()))

        composeRule.onNodeWithText("Nie udało się zapisać lub odczytać danych.").assertIsDisplayed()
        composeRule.onNodeWithText("Spróbuj ponownie").performClick()

        assertTrue(retried)
    }
}
