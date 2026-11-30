package com.wanderlist.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.wanderlist.data.local.settings.DataStoreSettingsRepository
import com.wanderlist.data.repository.RoomTripRepository
import com.wanderlist.domain.repository.SettingsRepository
import com.wanderlist.domain.repository.TripRepository
import com.wanderlist.ui.lock.BiometricAvailability
import com.wanderlist.ui.lock.SystemBiometricAvailability
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Powiązania repozytoriów tras i ustawień (właściciel: agent B). */
@Module
@InstallIn(SingletonComponent::class)
abstract class TripDataModule {
    @Binds
    abstract fun bindTripRepository(impl: RoomTripRepository): TripRepository

    @Binds
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindBiometricAvailability(impl: SystemBiometricAvailability): BiometricAvailability

    companion object {
        @Provides
        @Singleton
        fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
    }
}
