package com.wanderlist.data.fake

import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.Trip
import com.wanderlist.domain.model.TripDetails
import com.wanderlist.domain.repository.PlaceRepository
import com.wanderlist.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/** Wycieczki w pamięci do testów planera; miejsca bierze z podanego [places]. */
class TestTripRepository(
    private val places: PlaceRepository,
    trips: List<Trip> = emptyList(),
    tripPlaces: Map<Long, List<Long>> = emptyMap(),
) : TripRepository {
    val trips = MutableStateFlow(trips)
    val tripPlaces = MutableStateFlow(tripPlaces)
    var writeError: AppError? = null

    override fun observeTrips(): Flow<List<Trip>> = trips

    override fun observeTripDetails(id: Long): Flow<TripDetails?> =
        combine(trips, tripPlaces, places.observePlaces()) { list, refs, allPlaces ->
            val trip = list.find { it.id == id } ?: return@combine null
            TripDetails(trip, refs[id].orEmpty().mapNotNull { placeId -> allPlaces.find { it.id == placeId } })
        }

    override suspend fun addTrip(trip: Trip): Result<Long> {
        writeError?.let { return Result.failure(it) }
        val id = (trips.value.maxOfOrNull { it.id } ?: 0) + 1
        trips.update { it + trip.copy(id = id) }
        return Result.success(id)
    }

    override suspend fun updateTrip(trip: Trip): Result<Unit> {
        writeError?.let { return Result.failure(it) }
        trips.update { list -> list.map { if (it.id == trip.id) trip else it } }
        return Result.success(Unit)
    }

    override suspend fun deleteTrip(id: Long): Result<Unit> {
        writeError?.let { return Result.failure(it) }
        trips.update { list -> list.filterNot { it.id == id } }
        return Result.success(Unit)
    }

    override suspend fun setTripPlaces(tripId: Long, placeIds: List<Long>): Result<Unit> {
        writeError?.let { return Result.failure(it) }
        tripPlaces.update { it + (tripId to placeIds) }
        return Result.success(Unit)
    }
}
