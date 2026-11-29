package com.wanderlist.data.fake

import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.Route
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.repository.RouteRepository

/** Zapamiętuje zapytania; domyślnie zwraca trasę 1 km / 10 min przez podane punkty. */
class TestRouteRepository : RouteRepository {
    val requests = mutableListOf<Pair<List<GeoPoint>, TransportMode>>()
    var result: ((List<GeoPoint>, TransportMode) -> Result<Route>)? = null

    override suspend fun getRoute(points: List<GeoPoint>, mode: TransportMode): Result<Route> {
        requests += points to mode
        return result?.invoke(points, mode) ?: Result.success(Route(points, 1_000.0, 600.0, mode))
    }
}
