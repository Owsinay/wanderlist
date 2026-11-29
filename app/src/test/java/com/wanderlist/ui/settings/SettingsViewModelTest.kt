package com.wanderlist.ui.settings

import com.wanderlist.MainDispatcherRule
import com.wanderlist.data.fake.FakeBiometricAvailability
import com.wanderlist.data.fake.TestSettingsRepository
import com.wanderlist.domain.model.AppSettings
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.ThemeMode
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.ui.components.UiState
import com.wanderlist.ui.lock.BiometricStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = TestSettingsRepository()
    private val biometrics = FakeBiometricAvailability()
    private val viewModel by lazy { SettingsViewModel(repository, biometrics) }

    private fun TestScope.start(): SettingsViewModel {
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun SettingsViewModel.settings() = (uiState.value as UiState.Success).data

    @Test
    fun `exposes current settings`() = runTest {
        repository.settings.value = AppSettings(themeMode = ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, start().settings().themeMode)
    }

    @Test
    fun `changes are written and reflected in state`() = runTest {
        val vm = start()

        vm.onThemeChange(ThemeMode.LIGHT)
        vm.onDistanceUnitChange(DistanceUnit.MILES)
        vm.onTransportModeChange(TransportMode.WALKING)

        assertEquals(AppSettings(ThemeMode.LIGHT, DistanceUnit.MILES, TransportMode.WALKING), vm.settings())
    }

    @Test
    fun `enabling lock works when device can authenticate`() = runTest {
        val vm = start()

        vm.onBiometricLockChange(true)

        assertTrue(vm.settings().biometricLockEnabled)
    }

    @Test
    fun `enabling lock is refused with event when device cannot authenticate`() = runTest {
        biometrics.status = BiometricStatus.NOT_ENROLLED
        val vm = start()
        val events = mutableListOf<SettingsEvent>()
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.eventFlow.collect { events += it } }

        vm.onBiometricLockChange(true)

        assertFalse(vm.settings().biometricLockEnabled)
        assertEquals(BiometricStatus.NOT_ENROLLED, (events.single() as SettingsEvent.BiometricUnavailable).status)
    }

    @Test
    fun `disabling lock is always allowed`() = runTest {
        repository.settings.value = AppSettings(biometricLockEnabled = true)
        biometrics.status = BiometricStatus.NO_HARDWARE
        val vm = start()

        vm.onBiometricLockChange(false)

        assertFalse(repository.settings.first().biometricLockEnabled)
    }

    @Test
    fun `write failure emits error event`() = runTest {
        val failing = object : com.wanderlist.domain.repository.SettingsRepository by repository {
            override suspend fun setThemeMode(mode: ThemeMode) = throw java.io.IOException("disk full")
        }
        val vm = SettingsViewModel(failing, biometrics)
        val events = mutableListOf<SettingsEvent>()
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.eventFlow.collect { events += it } }

        vm.onThemeChange(ThemeMode.DARK)

        val error = (events.single() as SettingsEvent.ShowError).error
        assertTrue(error is com.wanderlist.domain.model.AppError.Network)
    }
}
