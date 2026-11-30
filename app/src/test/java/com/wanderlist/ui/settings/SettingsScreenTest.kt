package com.wanderlist.ui.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.AppSettings
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.ThemeMode
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.ui.components.UiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var theme: ThemeMode? = null
    private var unit: DistanceUnit? = null
    private var transport: TransportMode? = null
    private var lock: Boolean? = null
    private var retried = false

    private fun setContent(state: UiState<AppSettings>) {
        composeRule.setContent {
            SettingsContent(
                uiState = state,
                snackbarHostState = SnackbarHostState(),
                onBack = {},
                onRetry = { retried = true },
                onThemeChange = { theme = it },
                onDistanceUnitChange = { unit = it },
                onTransportModeChange = { transport = it },
                onBiometricLockChange = { lock = it },
            )
        }
    }

    @Test
    fun currentSettingsAreSelected() {
        setContent(UiState.Success(AppSettings(themeMode = ThemeMode.DARK, distanceUnit = DistanceUnit.MILES)))

        composeRule.onNodeWithText("Ciemny").assertIsSelected()
        composeRule.onNodeWithText("Mile (mi)").assertIsSelected()
        composeRule.onNodeWithText("Samochód").assertIsSelected()
    }

    @Test
    fun clickingOptionsReportsChanges() {
        setContent(UiState.Success(AppSettings()))

        composeRule.onNodeWithText("Jasny").performScrollTo().performClick()
        composeRule.onNodeWithText("Mile (mi)").performScrollTo().performClick()
        composeRule.onNodeWithText("Rower").performScrollTo().performClick()

        assertEquals(ThemeMode.LIGHT, theme)
        assertEquals(DistanceUnit.MILES, unit)
        assertEquals(TransportMode.CYCLING, transport)
    }

    @Test
    fun lockSwitchReflectsStateAndReportsToggle() {
        setContent(UiState.Success(AppSettings(biometricLockEnabled = true)))

        composeRule.onNodeWithText("Blokada aplikacji").performScrollTo().assertIsOn()
        composeRule.onNodeWithText("Blokada aplikacji").performClick()

        assertEquals(false, lock)
    }

    @Test
    fun errorStateOffersRetry() {
        setContent(UiState.Error(AppError.Database()))

        composeRule.onNodeWithText("Nie udało się zapisać lub odczytać danych.").assertIsDisplayed()
        composeRule.onNodeWithText("Spróbuj ponownie").performClick()

        assertTrue(retried)
    }
}
