package com.wanderlist.ui.planner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.MaterialTheme
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.wanderlist.R
import com.wanderlist.domain.model.GeoPoint
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.Route

/**
 * Mapa planera: ponumerowane pinezki przystanków i polilinia trasy. Kamera dopasowuje się do
 * wszystkich punktów, ale dopiero po załadowaniu mapy (wcześniej newLatLngBounds rzuca wyjątek).
 */
@Composable
internal fun PlannerMap(stops: List<Place>, route: Route?, modifier: Modifier = Modifier) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(stops.firstOrNull()?.location?.toLatLng() ?: POLAND_CENTER, 6f)
    }
    var mapLoaded by remember { mutableStateOf(false) }
    val boundsPoints = route?.points?.takeIf { it.size >= 2 } ?: stops.map { it.location }

    LaunchedEffect(mapLoaded, boundsPoints) {
        if (!mapLoaded || boundsPoints.isEmpty()) return@LaunchedEffect
        val update = if (boundsPoints.size == 1) {
            CameraUpdateFactory.newLatLngZoom(boundsPoints.first().toLatLng(), 13f)
        } else {
            val bounds = LatLngBounds.builder().apply { boundsPoints.forEach { include(it.toLatLng()) } }.build()
            CameraUpdateFactory.newLatLngBounds(bounds, BOUNDS_PADDING_PX)
        }
        runCatching { cameraPositionState.animate(update) }
    }

    val description = stringResource(R.string.planner_map_description, stops.size)
    val lineColor = MaterialTheme.colorScheme.primary
    GoogleMap(
        modifier = modifier.semantics { contentDescription = description },
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(zoomControlsEnabled = true, myLocationButtonEnabled = false, mapToolbarEnabled = false),
        onMapLoaded = { mapLoaded = true },
    ) {
        stops.forEachIndexed { index, place ->
            key(place.id) {
                val state = remember { MarkerState(place.location.toLatLng()) }
                state.position = place.location.toLatLng()
                Marker(state = state, title = "${index + 1}. ${place.name}")
            }
        }
        if (route != null && route.points.size >= 2) {
            Polyline(points = route.points.map { it.toLatLng() }, color = lineColor, width = 12f)
        }
    }
}

private val POLAND_CENTER = LatLng(52.0, 19.4)
private const val BOUNDS_PADDING_PX = 96

private fun GeoPoint.toLatLng() = LatLng(latitude, longitude)
