package com.wanderlist.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

/**
 * Jeden wspólny zegar dla całej aplikacji. Strefa lokalna, bo przypadki użycia liczą „dzisiaj”
 * (np. data odwiedzin nie może być z przyszłości); cache sieciowy używa tylko clock.millis().
 * W testach podstawiany jest stały zegar.
 */
@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
