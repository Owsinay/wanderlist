package com.wanderlist.ui.trips

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wanderlist.R
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.domain.model.Trip
import com.wanderlist.domain.usecase.TripNameError
import com.wanderlist.domain.usecase.ValidateTripInputUseCase
import com.wanderlist.ui.components.UiState
import com.wanderlist.ui.components.messageRes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun TripsScreen(
    onTripClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is TripsEvent.ShowError -> snackbarHostState.showSnackbar(context.getString(event.error.messageRes()))
            }
        }
    }

    TripsContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onTripClick = onTripClick,
        onSettingsClick = onSettingsClick,
        onAddClick = viewModel::onAddClick,
        onEditClick = viewModel::onEditClick,
        onDeleteRequest = viewModel::onDeleteRequest,
        onRetry = viewModel::retry,
        onNameChange = viewModel::onNameChange,
        onDateChange = viewModel::onDateChange,
        onModeChange = viewModel::onModeChange,
        onSave = viewModel::onSave,
        onFormDismiss = viewModel::onFormDismiss,
        onDeleteConfirm = viewModel::onDeleteConfirm,
        onDeleteDismiss = viewModel::onDeleteDismiss,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripsContent(
    uiState: TripsUiState,
    snackbarHostState: SnackbarHostState,
    onTripClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Trip) -> Unit,
    onDeleteRequest: (Trip) -> Unit,
    onRetry: () -> Unit,
    onNameChange: (String) -> Unit,
    onDateChange: (LocalDate?) -> Unit,
    onModeChange: (TransportMode) -> Unit,
    onSave: () -> Unit,
    onFormDismiss: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_trips)) },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.screen_settings))
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.trips_add))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
        when (val state = uiState.trips) {
            UiState.Loading -> CenteredBox(contentModifier) { CircularProgressIndicator() }
            is UiState.Error -> CenteredBox(contentModifier) {
                Text(stringResource(state.error.messageRes()), textAlign = TextAlign.Center)
                OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.trips_retry)) }
            }
            is UiState.Success -> if (state.data.isEmpty()) {
                CenteredBox(contentModifier) {
                    Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(48.dp))
                    Text(stringResource(R.string.trips_empty_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.trips_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = contentModifier,
                    contentPadding = PaddingValues(bottom = 88.dp),
                ) {
                    items(state.data, key = { it.id }) { trip ->
                        TripRow(trip, onTripClick, onEditClick, onDeleteRequest)
                    }
                }
            }
        }
    }

    uiState.form?.let { form ->
        TripFormDialog(form, onNameChange, onDateChange, onModeChange, onSave, onFormDismiss)
    }
    uiState.tripToDelete?.let { trip ->
        AlertDialog(
            onDismissRequest = onDeleteDismiss,
            title = { Text(stringResource(R.string.trip_delete_title)) },
            text = { Text(stringResource(R.string.trip_delete_message, trip.name)) },
            confirmButton = { TextButton(onClick = onDeleteConfirm) { Text(stringResource(R.string.trip_delete_confirm)) } },
            dismissButton = { TextButton(onClick = onDeleteDismiss) { Text(stringResource(R.string.trip_form_cancel)) } },
        )
    }
}

@Composable
private fun CenteredBox(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) { content() }
}

@Composable
private fun TripRow(
    trip: Trip,
    onTripClick: (Long) -> Unit,
    onEditClick: (Trip) -> Unit,
    onDeleteRequest: (Trip) -> Unit,
) {
    val modeLabel = stringResource(trip.transportMode.labelRes())
    ListItem(
        modifier = Modifier.clickable { onTripClick(trip.id) },
        leadingContent = { Icon(trip.transportMode.icon(), contentDescription = modeLabel) },
        headlineContent = { Text(trip.name) },
        supportingContent = { Text(trip.date?.let(::formatDate) ?: stringResource(R.string.trips_no_date)) },
        trailingContent = {
            Row {
                IconButton(onClick = { onEditClick(trip) }) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.trips_edit))
                }
                IconButton(onClick = { onDeleteRequest(trip) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.trips_delete))
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripFormDialog(
    form: TripForm,
    onNameChange: (String) -> Unit,
    onDateChange: (LocalDate?) -> Unit,
    onModeChange: (TransportMode) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (form.id == null) R.string.trip_form_title_add else R.string.trip_form_title_edit))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.trip_form_name)) },
                    singleLine = true,
                    isError = form.nameError != null,
                    supportingText = form.nameError?.let { error -> { Text(nameErrorText(error)) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Text(form.date?.let(::formatDate) ?: stringResource(R.string.trip_form_date_pick))
                    }
                    if (form.date != null) {
                        TextButton(onClick = { onDateChange(null) }) { Text(stringResource(R.string.trip_form_date_clear)) }
                    }
                }
                Text(stringResource(R.string.trip_form_mode), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransportMode.entries.forEach { mode ->
                        FilterChip(
                            selected = form.transportMode == mode,
                            onClick = { onModeChange(mode) },
                            label = { Text(stringResource(mode.labelRes())) },
                        )
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onSave) { Text(stringResource(R.string.trip_form_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.trip_form_cancel)) } },
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = form.date?.toPickerMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onDateChange(it.toLocalDate()) }
                    showDatePicker = false
                }) { Text(stringResource(R.string.trip_form_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.trip_form_cancel)) }
            },
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun nameErrorText(error: TripNameError): String = when (error) {
    TripNameError.EMPTY -> stringResource(R.string.trip_name_error_empty)
    TripNameError.TOO_LONG -> stringResource(R.string.trip_name_error_too_long, ValidateTripInputUseCase.MAX_NAME_LENGTH)
}

@StringRes
private fun TransportMode.labelRes(): Int = when (this) {
    TransportMode.DRIVING -> R.string.trip_mode_driving
    TransportMode.WALKING -> R.string.trip_mode_walking
    TransportMode.CYCLING -> R.string.trip_mode_cycling
}

private fun TransportMode.icon(): ImageVector = when (this) {
    TransportMode.DRIVING -> Icons.Filled.DirectionsCar
    TransportMode.WALKING -> Icons.Filled.DirectionsWalk
    TransportMode.CYCLING -> Icons.Filled.DirectionsBike
}

private fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

/** DatePicker Material 3 liczy daty jako północ UTC. */
private fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
