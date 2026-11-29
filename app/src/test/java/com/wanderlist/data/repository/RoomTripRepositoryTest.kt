package com.wanderlist.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wanderlist.data.local.AppDatabase
import com.wanderlist.data.local.entity.PlaceEntity
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.PlaceStatus
import com.wanderlist.domain.model.Priority
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.model.Trip
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomTripRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: RoomTripRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomTripRepository(db.tripDao())
    }

    @After
    fun tearDown() = db.close()

    private suspend fun insertPlace(name: String): Long = db.placeDao().insert(
        PlaceEntity(
            name = name, latitude = 50.0, longitude = 19.0, address = null, categoryId = null,
            status = PlaceStatus.WANT_TO_VISIT, priority = Priority.MEDIUM, note = null, createdAt = Instant.EPOCH,
        ),
    )

    @Test
    fun `added trip is observed with generated id`() = runTest {
        val id = repository.addTrip(Trip(name = " Krakow ", date = LocalDate.of(2026, 7, 1))).getOrThrow()

        val trips = repository.observeTrips().first()

        assertEquals(1, trips.size)
        assertEquals(id, trips[0].id)
        assertEquals("Krakow", trips[0].name)
        assertEquals(LocalDate.of(2026, 7, 1), trips[0].date)
    }

    @Test
    fun `trips are sorted by date descending with undated last`() = runTest {
        repository.addTrip(Trip(name = "stara", date = LocalDate.of(2026, 1, 1)))
        repository.addTrip(Trip(name = "bez daty"))
        repository.addTrip(Trip(name = "nowa", date = LocalDate.of(2026, 9, 1)))

        assertEquals(listOf("nowa", "stara", "bez daty"), repository.observeTrips().first().map { it.name })
    }

    @Test
    fun `blank name is a validation error and nothing is saved`() = runTest {
        val error = repository.addTrip(Trip(name = "  ")).exceptionOrNull()

        assertTrue(error is AppError.Validation)
        assertTrue(repository.observeTrips().first().isEmpty())
    }

    @Test
    fun `update changes fields`() = runTest {
        val id = repository.addTrip(Trip(name = "A")).getOrThrow()

        repository.updateTrip(Trip(id = id, name = "B", transportMode = TransportMode.CYCLING)).getOrThrow()

        val trip = repository.observeTrips().first().single()
        assertEquals("B", trip.name)
        assertEquals(TransportMode.CYCLING, trip.transportMode)
    }

    @Test
    fun `updating missing trip is NotFound`() = runTest {
        assertTrue(repository.updateTrip(Trip(id = 99, name = "x")).exceptionOrNull() is AppError.NotFound)
    }

    @Test
    fun `delete removes trip but keeps places`() = runTest {
        val tripId = repository.addTrip(Trip(name = "A")).getOrThrow()
        val placeId = insertPlace("Wawel")
        repository.setTripPlaces(tripId, listOf(placeId)).getOrThrow()

        repository.deleteTrip(tripId).getOrThrow()

        assertTrue(repository.observeTrips().first().isEmpty())
        assertNull(repository.observeTripDetails(tripId).first())
        assertEquals(1, db.placeDao().observeAll().first().size)
    }

    @Test
    fun `deleting missing trip is NotFound`() = runTest {
        assertTrue(repository.deleteTrip(42).exceptionOrNull() is AppError.NotFound)
    }

    @Test
    fun `trip places keep the given order and can be replaced`() = runTest {
        val tripId = repository.addTrip(Trip(name = "A")).getOrThrow()
        val a = insertPlace("A")
        val b = insertPlace("B")
        val c = insertPlace("C")

        repository.setTripPlaces(tripId, listOf(c, a, b)).getOrThrow()
        assertEquals(listOf("C", "A", "B"), repository.observeTripDetails(tripId).first()!!.places.map { it.name })

        repository.setTripPlaces(tripId, listOf(b, c)).getOrThrow()
        assertEquals(listOf("B", "C"), repository.observeTripDetails(tripId).first()!!.places.map { it.name })
    }

    @Test
    fun `duplicate place ids are ignored`() = runTest {
        val tripId = repository.addTrip(Trip(name = "A")).getOrThrow()
        val a = insertPlace("A")

        repository.setTripPlaces(tripId, listOf(a, a)).getOrThrow()

        assertEquals(1, repository.observeTripDetails(tripId).first()!!.places.size)
    }

    @Test
    fun `unknown place id fails with Database error`() = runTest {
        val tripId = repository.addTrip(Trip(name = "A")).getOrThrow()

        assertTrue(repository.setTripPlaces(tripId, listOf(12345)).exceptionOrNull() is AppError.Database)
    }
}
