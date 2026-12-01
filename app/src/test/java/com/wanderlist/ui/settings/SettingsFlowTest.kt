package com.wanderlist.ui.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.wanderlist.MainDispatcherRule
import com.wanderlist.data.fake.FakeBiometricAvailability
import com.wanderlist.data.fake.TestSettingsRepository
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Przełączanie motywu i jednostek: prawdziwy [SettingsViewModel] zapisuje do repozytorium, ekran odświeża zaznaczenie. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsFlowTest {
    @get:Rule(order = 0)
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val repository = TestSettingsRepository()
    private val viewModel by lazy { SettingsViewModel(repository, FakeBiometricAvailability()) }

    private fun setContent() {
        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            SettingsContent(
                uiState = state,
                snackbarHostState = SnackbarHostState(),
                onBack = {},
                onRetry = viewModel::retry,
                onThemeChange = viewModel::onThemeChange,
                onDistanceUnitChange = viewModel::onDistanceUnitChange,
                onTransportModeChange = viewModel::onTransportModeChange,
                onBiometricLockChange = viewModel::onBiometricLockChange,
            )
        }
    }

    @Test
    fun switchingThemeSavesItAndUpdatesSelection() {
        setContent()
        composeRule.onNodeWithText("Zgodny z systemem").performScrollTo().assertIsSelected()

        composeRule.onNodeWithText("Ciemny").performScrollTo().performClick()

        composeRule.onNodeWithText("Ciemny").assertIsSelected()
        assertEquals(ThemeMode.DARK, repository.settings.value.themeMode)

        composeRule.onNodeWithText("Jasny").performScrollTo().performClick()

        composeRule.onNodeWithText("Jasny").assertIsSelected()
        assertEquals(ThemeMode.LIGHT, repository.settings.value.themeMode)
    }

    @Test
    fun switchingDistanceUnitSavesIt() {
        setContent()

        composeRule.onNodeWithText("Mile (mi)").performScrollTo().performClick()

        composeRule.onNodeWithText("Mile (mi)").assertIsSelected()
        assertEquals(DistanceUnit.MILES, repository.settings.value.distanceUnit)
    }
}
