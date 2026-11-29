package com.wanderlist.ui.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wanderlist.BuildConfig
import com.wanderlist.R
import com.wanderlist.domain.model.AppError
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.Place
import com.wanderlist.domain.model.Route
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.ui.components.formatDistance
import com.wanderlist.ui.components.messageRes
import com.wanderlist.ui.components.rememberErrorMessage

@Composable
fun PlannerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlannerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage = rememberErrorMessage()

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is PlannerEvent.ShowError -> snackbarHostState.showSnackbar(errorMessage(event.error))
            }
        }
    }

    PlannerContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRetryLoad = viewModel::retryLoad,
        onRetryRoute = viewModel::retryRoute,
        onModeChange = viewModel::setTransportMode,
        onOpenPicker = viewModel::openPicker,
        onClosePicker = viewModel::closePicker,
        onAddStop = viewModel::addStop,
        onRemoveStop = viewModel::removeStop,
        onMoveStop = viewModel::moveStop,
        modifier = modifier,
    )
}

/**
 * Bezstanowa treść planera. Mapa jest slotem [routeMap], bo Google Maps nie działa w testach Robolectric –
 * test podaje pusty slot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlannerContent(
    uiState: PlannerUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit,
    onRetryRoute: () -> Unit,
    onModeChange: (TransportMode) -> Unit,
    onOpenPicker: () -> Unit,
    onClosePicker: () -> Unit,
    onAddStop: (Long) -> Unit,
    onRemoveStop: (Long) -> Unit,
    onMoveStop: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    routeMap: @Composable (stops: List<Place>, route: Route?, modifier: Modifier) -> Unit = { stops, route, mapModifier ->
        if (BuildConfig.HAS_MAPS_KEY) {
            PlannerMap(stops, route, mapModifier)
        } else {
            MissingMapKey(mapModifier)
        }
    },
) {
    val trip = uiState.trip
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text((trip as? TripLoadState.Loaded)?.details?.trip?.name ?: stringResource(R.string.screen_planner))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
        when (trip) {
            TripLoadState.Loading -> Box(contentModifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is TripLoadState.Failed -> Column(
                modifier = contentModifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(trip.error.messageRes()), textAlign = TextAlign.Center)
                if (trip.error !is AppError.NotFound) {
                    OutlinedButton(onClick = onRetryLoad) { Text(stringResource(R.string.planner_retry)) }
                }
            }
            is TripLoadState.Loaded -> Column(contentModifier) {
                val stops = trip.details.places
                routeMap(
                    stops,
                    (uiState.route as? RouteState.Ready)?.route,
                    Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    TransportModeSelector(trip.details.trip.transportMode, onModeChange)
                    RouteSummary(uiState.route, uiState.distanceUnit, onRetryRoute)
                    Text(
                        stringResource(R.string.planner_stops_title, stops.size),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (stops.isEmpty()) {
                        Text(stringResource(R.string.planner_stops_empty), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        ReorderableStopList(stops = stops, onMove = onMoveStop, onRemove = onRemoveStop)
                    }
                    OutlinedButton(onClick = onOpenPicker, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(stringResource(R.string.planner_add_stop), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }

    if (uiState.isPickerOpen) {
        PlacePickerDialog(uiState.availablePlaces, onAddStop, onClosePicker)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransportModeSelector(selected: TransportMode, onModeChange: (TransportMode) -> Unit) {
    val label = stringResource(R.string.planner_mode)
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
    ) {
        TransportMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onModeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, TransportMode.entries.size),
            ) { Text(stringResource(mode.labelRes())) }
        }
    }
}

@Composable
private fun RouteSummary(state: RouteState, unit: DistanceUnit, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (state) {
                RouteState.NeedsMorePoints -> Text(stringResource(R.string.planner_need_more_points))
                RouteState.Loading -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.planner_route_loading))
                }
                is RouteState.Ready -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        SummaryValue(stringResource(R.string.planner_distance_label), formatDistance(state.route.distanceMeters, unit))
                        SummaryValue(stringResource(R.string.planner_duration_label), formatDuration(state.route.durationSeconds))
                    }
                    if (state.route.isFromCache) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.planner_offline), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is RouteState.Failed -> {
                    val message = if (state.error is AppError.NotFound) {
                        stringResource(R.string.planner_route_not_found)
                    } else {
                        stringResource(state.error.messageRes())
                    }
                    Text(message)
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.planner_retry)) }
                }
            }
        }
    }
}

@Composable
private fun SummaryValue(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun PlacePickerDialog(places: List<Place>, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.planner_pick_title)) },
        text = {
            if (places.isEmpty()) {
                Text(stringResource(R.string.planner_pick_empty))
            } else {
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(places, key = { it.id }) { place ->
                        ListItem(
                            headlineContent = { Text(place.name) },
                            supportingContent = place.address?.let { { Text(it) } },
                            modifier = Modifier.semantics(mergeDescendants = true) {},
                            trailingContent = {
                                IconButton(onClick = { onPick(place.id) }) {
                                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.planner_add_stop))
                                }
                            },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.planner_close)) } },
    )
}

@Composable
private fun MissingMapKey(modifier: Modifier) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceVariant) {
        Box(Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.map_missing_api_key), textAlign = TextAlign.Center)
        }
    }
}

/** Numer przystanku w kółku – ten sam numer co na pinezce mapy. */
@Composable
internal fun StopNumber(number: Int) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                number.toString(),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

internal fun TransportMode.labelRes(): Int = when (this) {
    TransportMode.DRIVING -> R.string.trip_mode_driving
    TransportMode.WALKING -> R.string.trip_mode_walking
    TransportMode.CYCLING -> R.string.trip_mode_cycling
}

