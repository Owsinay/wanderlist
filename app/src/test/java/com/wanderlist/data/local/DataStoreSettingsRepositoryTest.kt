package com.wanderlist.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.wanderlist.data.local.settings.DataStoreSettingsRepository
import com.wanderlist.domain.model.AppSettings
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.ThemeMode
import com.wanderlist.domain.model.TransportMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: DataStoreSettingsRepository

    @Before
    fun setUp() {
        scope = CoroutineScope(UnconfinedTestDispatcher() + Job())
        dataStore = PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("settings.preferences_pb") }
        repository = DataStoreSettingsRepository(dataStore)
    }

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun `empty store gives default settings`() = runTest {
        assertEquals(AppSettings(), repository.settings.first())
    }

    @Test
    fun `each setting is saved independently`() = runTest {
        repository.setThemeMode(ThemeMode.DARK)
        repository.setDistanceUnit(DistanceUnit.MILES)
        repository.setDefaultTransportMode(TransportMode.CYCLING)
        repository.setBiometricLockEnabled(true)

        assertEquals(
            AppSettings(ThemeMode.DARK, DistanceUnit.MILES, TransportMode.CYCLING, biometricLockEnabled = true),
            repository.settings.first(),
        )
    }

    @Test
    fun `changing one setting keeps the others`() = runTest {
        repository.setThemeMode(ThemeMode.LIGHT)
        repository.setDistanceUnit(DistanceUnit.MILES)

        repository.setThemeMode(ThemeMode.DARK)

        val settings = repository.settings.first()
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals(DistanceUnit.MILES, settings.distanceUnit)
    }

    @Test
    fun `unknown stored value falls back to default`() = runTest {
        dataStore.edit {
            it[DataStoreSettingsRepository.THEME_MODE] = "NEON"
            it[DataStoreSettingsRepository.DEFAULT_TRANSPORT] = "TELEPORT"
        }

        val settings = repository.settings.first()

        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(TransportMode.DRIVING, settings.defaultTransportMode)
    }

    @Test
    fun `biometric lock can be turned off again`() = runTest {
        repository.setBiometricLockEnabled(true)
        repository.setBiometricLockEnabled(false)

        assertEquals(false, repository.settings.first().biometricLockEnabled)
    }
}
