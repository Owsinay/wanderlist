package com.wanderlist.data.repository

import com.wanderlist.data.common.runCatchingApp
import com.wanderlist.data.local.dao.TripDao
import com.wanderlist.data.local.entity.PlaceEntity
import com.wanderlist.data.local.entity.TripEntity
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.Trip
import com.wanderlist.domain.model.TripDetails
import com.wanderlist.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Wycieczki w Room. Metody suspend są bezpieczne dla głównego wątku (Room przełącza wątek sam). */
@Singleton
class RoomTripRepository @Inject constructor(
    private val dao: TripDao,
) : TripRepository {

    override fun observeTrips(): Flow<List<Trip>> =
        dao.observeAll().map { list -> list.map { it.toTrip() } }

    override fun observeTripDetails(id: Long): Flow<TripDetails?> =
        combine(dao.observeById(id), dao.observePlacesForTrip(id)) { trip, places ->
            trip?.let { TripDetails(it.toTrip(), places.map { place -> place.toPlace() }) }
        }

    override suspend fun addTrip(trip: Trip): Result<Long> = runCatchingApp {
        requireName(trip)
        dao.insert(trip.copy(id = 0).toEntity())
    }

    override suspend fun updateTrip(trip: Trip): Result<Unit> = runCatchingApp {
        requireName(trip)
        if (dao.update(trip.toEntity()) == 0) throw AppError.NotFound()
    }

    override suspend fun deleteTrip(id: Long): Result<Unit> = runCatchingApp {
        if (dao.deleteById(id) == 0) throw AppError.NotFound()
    }

    override suspend fun setTripPlaces(tripId: Long, placeIds: List<Long>): Result<Unit> = runCatchingApp {
        dao.replaceTripPlaces(tripId, placeIds.distinct())
    }

    private fun requireName(trip: Trip) {
        if (trip.name.isBlank()) throw AppError.Validation("name", "empty")
    }

    private fun TripEntity.toTrip() = Trip(id = id, name = name, date = date, transportMode = transportMode)

    private fun Trip.toEntity() = TripEntity(id = id, name = name.trim(), date = date, transportMode = transportMode)

    private fun PlaceEntity.toPlace() = Place(
        id = id,
        name = name,
        location = GeoPoint(latitude, longitude),
        address = address,
        categoryId = categoryId,
        status = status,
        priority = priority,
        note = note,
        createdAt = createdAt,
    )
}
