package com.wanderlist.domain.usecase

import com.wanderlist.domain.model.Category
import com.wanderlist.domain.model.CategoryStatistics
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.PlaceStatus
import com.wanderlist.domain.model.RecentVisit
import com.wanderlist.domain.model.Statistics
import com.wanderlist.domain.model.Visit
import javax.inject.Inject

/** Czysta funkcja bez zależności od Androida: liczy statystyki z miejsc, odwiedzin i kategorii. */
class ComputeStatisticsUseCase @Inject constructor() {
    operator fun invoke(
        places: List<Place>,
        visits: List<Visit>,
        categories: List<Category>,
        recentLimit: Int = DEFAULT_RECENT_LIMIT,
    ): Statistics {
        val placesById = places.associateBy { it.id }
        val categoriesById = categories.associateBy { it.id }
        // Odwiedziny usuniętych miejsc ignorujemy, żeby nie zaburzały średniej ani listy.
        val knownVisits = visits.filter { it.placeId in placesById }

        val visitedCategories = places
            .groupBy { it.categoryId?.let(categoriesById::get) }
            .map { (category, group) ->
                CategoryStatistics(
                    category = category,
                    visitedPlaces = group.count { it.status == PlaceStatus.VISITED },
                    totalPlaces = group.size,
                )
            }
            .filter { it.visitedPlaces > 0 }
            .sortedWith(
                compareByDescending<CategoryStatistics> { it.visitedPlaces }
                    .thenBy { it.category?.name?.lowercase() ?: "￿" },
            )

        val recent = knownVisits
            .sortedWith(compareByDescending<Visit> { it.date }.thenByDescending { it.id })
            .take(recentLimit)
            .map { RecentVisit(it, placesById.getValue(it.placeId).name) }

        return Statistics(
            totalPlaces = places.size,
            visitedPlaces = places.count { it.status == PlaceStatus.VISITED },
            totalVisits = knownVisits.size,
            averageRating = knownVisits.takeIf { it.isNotEmpty() }?.map { it.rating }?.average(),
            visitedCategories = visitedCategories,
            recentVisits = recent,
        )
    }

    companion object {
        const val DEFAULT_RECENT_LIMIT = 5
    }
}
