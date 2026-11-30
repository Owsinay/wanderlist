package com.wanderlist.domain.usecase

import com.wanderlist.domain.model.Category
import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.PlaceStatus
import com.wanderlist.domain.model.Visit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ComputeStatisticsUseCaseTest {
    private val compute = ComputeStatisticsUseCase()

    private val nature = Category(id = 1, name = "Natura", iconKey = "nature", color = 0xFF43A047)
    private val museum = Category(id = 2, name = "Muzeum", iconKey = "museum", color = 0xFF5E35B1)
    private val categories = listOf(nature, museum)

    private fun place(id: Long, name: String, categoryId: Long? = null, visited: Boolean = false) = Place(
        id = id, name = name, location = GeoPoint(50.0, 19.0), categoryId = categoryId,
        status = if (visited) PlaceStatus.VISITED else PlaceStatus.WANT_TO_VISIT,
    )

    private fun visit(id: Long, placeId: Long, date: String, rating: Int = 4) =
        Visit(id = id, placeId = placeId, date = LocalDate.parse(date), rating = rating)

    @Test
    fun `empty data gives zeros and no average`() {
        val stats = compute(emptyList(), emptyList(), categories)

        assertEquals(0, stats.totalPlaces)
        assertEquals(0, stats.completionPercent)
        assertNull(stats.averageRating)
        assertEquals(emptyList<Any>(), stats.visitedCategories)
        assertEquals(emptyList<Any>(), stats.recentVisits)
    }

    @Test
    fun `counts visited and want to visit places`() {
        val places = listOf(place(1, "A", visited = true), place(2, "B"), place(3, "C"))

        val stats = compute(places, emptyList(), categories)

        assertEquals(3, stats.totalPlaces)
        assertEquals(1, stats.visitedPlaces)
        assertEquals(2, stats.wantToVisitPlaces)
    }

    @Test
    fun `completion percent is rounded`() {
        val places = listOf(place(1, "A", visited = true), place(2, "B"), place(3, "C"))

        assertEquals(33, compute(places, emptyList(), categories).completionPercent)
        assertEquals(
            100,
            compute(places.map { it.copy(status = PlaceStatus.VISITED) }, emptyList(), categories).completionPercent,
        )
        assertEquals(
            67,
            compute(places.map { it.copy(status = if (it.id == 3L) PlaceStatus.WANT_TO_VISIT else PlaceStatus.VISITED) }, emptyList(), categories)
                .completionPercent,
        )
    }

    @Test
    fun `average rating covers all visits`() {
        val places = listOf(place(1, "A", visited = true), place(2, "B", visited = true))
        val visits = listOf(visit(1, 1, "2026-05-01", 5), visit(2, 2, "2026-05-02", 4), visit(3, 2, "2026-05-03", 3))

        val stats = compute(places, visits, categories)

        assertEquals(3, stats.totalVisits)
        assertEquals(4.0, stats.averageRating!!, 0.0001)
    }

    @Test
    fun `visited categories lists only categories with a visited place, most visited first`() {
        val places = listOf(
            place(1, "Tatry", categoryId = 1, visited = true),
            place(2, "Bieszczady", categoryId = 1, visited = true),
            place(3, "Mazury", categoryId = 1),
            place(4, "Wawel", categoryId = 2, visited = true),
            place(5, "Sukiennice", categoryId = 2),
            place(6, "Zamek", categoryId = null),
        )

        val result = compute(places, emptyList(), categories).visitedCategories

        assertEquals(listOf("Natura", "Muzeum"), result.map { it.category?.name })
        assertEquals(2 to 3, result[0].visitedPlaces to result[0].totalPlaces)
        assertEquals(1 to 2, result[1].visitedPlaces to result[1].totalPlaces)
    }

    @Test
    fun `places without category are grouped last`() {
        val places = listOf(
            place(1, "A", categoryId = null, visited = true),
            place(2, "B", categoryId = 2, visited = true),
        )

        val result = compute(places, emptyList(), categories).visitedCategories

        assertEquals(listOf("Muzeum", null), result.map { it.category?.name })
    }

    @Test
    fun `unknown category id is treated as no category`() {
        val places = listOf(place(1, "A", categoryId = 99, visited = true))

        val result = compute(places, emptyList(), categories).visitedCategories

        assertEquals(listOf(null), result.map { it.category })
    }

    @Test
    fun `recent visits are newest first, limited, with place names`() {
        val places = (1L..7L).map { place(it, "M$it", visited = true) }
        val visits = (1L..7L).map { visit(it, it, "2026-05-0$it") }

        val recent = compute(places, visits, categories).recentVisits

        assertEquals(listOf("M7", "M6", "M5", "M4", "M3"), recent.map { it.placeName })
    }

    @Test
    fun `visits on the same day are ordered by newest id`() {
        val places = listOf(place(1, "A", visited = true), place(2, "B", visited = true))
        val visits = listOf(visit(1, 1, "2026-05-01"), visit(2, 2, "2026-05-01"))

        assertEquals(listOf("B", "A"), compute(places, visits, categories).recentVisits.map { it.placeName })
    }

    @Test
    fun `visits of deleted places are ignored`() {
        val places = listOf(place(1, "A", visited = true))
        val visits = listOf(visit(1, 1, "2026-05-01", 5), visit(2, 404, "2026-05-02", 1))

        val stats = compute(places, visits, categories)

        assertEquals(1, stats.totalVisits)
        assertEquals(5.0, stats.averageRating!!, 0.0001)
        assertEquals(listOf("A"), stats.recentVisits.map { it.placeName })
    }
}
