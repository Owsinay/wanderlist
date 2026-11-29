package com.wanderlist.ui.lock

import com.wanderlist.MainDispatcherRule
import com.wanderlist.data.fake.FakeBiometricAvailability
import com.wanderlist.data.fake.TestSettingsRepository
import com.wanderlist.domain.model.AppSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class LockViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val biometrics = FakeBiometricAvailability()

    private fun viewModel(lockEnabled: Boolean, settings: TestSettingsRepository = TestSettingsRepository(AppSettings(biometricLockEnabled = lockEnabled))) =
        LockViewModel(settings, biometrics)

    @Test
    fun `lock disabled opens the app immediately`() = runTest {
        assertEquals(LockState.Unlocked, viewModel(lockEnabled = false).state.value)
    }

    @Test
    fun `lock enabled starts locked`() = runTest {
        assertEquals(LockState.Locked(), viewModel(lockEnabled = true).state.value)
    }

    @Test
    fun `successful authentication unlocks`() = runTest {
        val vm = viewModel(lockEnabled = true)

        vm.onAuthenticated()

        assertEquals(LockState.Unlocked, vm.state.value)
    }

    @Test
    fun `failed or cancelled authentication stays locked and allows retry`() = runTest {
        val vm = viewModel(lockEnabled = true)

        vm.onAuthenticationFailed()

        assertEquals(LockState.Locked(failed = true), vm.state.value)
    }

    @Test
    fun `no biometrics or screen lock on device gives escape hatch instead of permanent lockout`() = runTest {
        biometrics.status = BiometricStatus.NOT_ENROLLED

        val vm = viewModel(lockEnabled = true)

        assertEquals(LockState.CannotAuthenticate(BiometricStatus.NOT_ENROLLED), vm.state.value)
    }

    @Test
    fun `disabling lock from escape hatch turns the setting off and opens the app`() = runTest {
        biometrics.status = BiometricStatus.NO_HARDWARE
        val settings = TestSettingsRepository(AppSettings(biometricLockEnabled = true))
        val vm = viewModel(lockEnabled = true, settings = settings)

        vm.disableLock()

        assertEquals(LockState.Unlocked, vm.state.value)
        assertFalse(settings.settings.first().biometricLockEnabled)
    }
}
