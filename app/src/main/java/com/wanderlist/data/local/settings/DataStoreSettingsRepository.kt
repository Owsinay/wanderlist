package com.wanderlist.data.local.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.wanderlist.domain.model.AppSettings
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.ThemeMode
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ustawienia aplikacji w Preferences DataStore. Enumy zapisujemy jako tekst (nazwa), a nieznana lub
 * uszkodzona wartość daje ustawienie domyślne zamiast awarii.
 */
@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            val defaults = AppSettings()
            AppSettings(
                themeMode = prefs[THEME_MODE].toEnum(defaults.themeMode),
                distanceUnit = prefs[DISTANCE_UNIT].toEnum(defaults.distanceUnit),
                defaultTransportMode = prefs[DEFAULT_TRANSPORT].toEnum(defaults.defaultTransportMode),
                biometricLockEnabled = prefs[BIOMETRIC_LOCK] ?: defaults.biometricLockEnabled,
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setDistanceUnit(unit: DistanceUnit) {
        dataStore.edit { it[DISTANCE_UNIT] = unit.name }
    }

    override suspend fun setDefaultTransportMode(mode: TransportMode) {
        dataStore.edit { it[DEFAULT_TRANSPORT] = mode.name }
    }

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
        dataStore.edit { it[BIOMETRIC_LOCK] = enabled }
    }

    private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
        enumValues<E>().firstOrNull { it.name == this } ?: default

    internal companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val DEFAULT_TRANSPORT = stringPreferencesKey("default_transport_mode")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
    }
}
