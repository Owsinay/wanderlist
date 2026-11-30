package com.wanderlist.domain.model

/** Podsumowanie listy miejsc i odwiedzin pokazywane na ekranie Statystyki. */
data class Statistics(
    val totalPlaces: Int,
    val visitedPlaces: Int,
    val totalVisits: Int,
    /** Średnia ocena ze wszystkich odwiedzin albo null, gdy nie ma żadnych. */
    val averageRating: Double?,
    /** Tylko kategorie, w których jest co najmniej jedno odwiedzone miejsce. */
    val visitedCategories: List<CategoryStatistics>,
    val recentVisits: List<RecentVisit>,
) {
    val wantToVisitPlaces: Int get() = totalPlaces - visitedPlaces

    /** Procent zrealizowanej listy (0–100); przy pustej liście 0. */
    val completionPercent: Int
        get() = if (totalPlaces == 0) 0 else Math.round(visitedPlaces * 100f / totalPlaces)
}

/** [category] = null oznacza miejsca bez kategorii. */
data class CategoryStatistics(
    val category: Category?,
    val visitedPlaces: Int,
    val totalPlaces: Int,
)

data class RecentVisit(
    val visit: Visit,
    val placeName: String,
)
