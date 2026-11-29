package com.wanderlist.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wanderlist.R
import com.wanderlist.domain.model.AppSettings
import com.wanderlist.domain.model.DistanceUnit
import com.wanderlist.domain.model.ThemeMode
import com.wanderlist.domain.model.TransportMode
import com.wanderlist.ui.components.UiState
import com.wanderlist.ui.components.messageRes
import com.wanderlist.ui.lock.BiometricStatus

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            val message = when (event) {
                is SettingsEvent.ShowError -> context.getString(event.error.messageRes())
                is SettingsEvent.BiometricUnavailable -> context.getString(event.status.messageRes())
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    SettingsContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRetry = viewModel::retry,
        onThemeChange = viewModel::onThemeChange,
        onDistanceUnitChange = viewModel::onDistanceUnitChange,
        onTransportModeChange = viewModel::onTransportModeChange,
        onBiometricLockChange = viewModel::onBiometricLockChange,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsContent(
    uiState: UiState<AppSettings>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onDistanceUnitChange: (DistanceUnit) -> Unit,
    onTransportModeChange: (TransportMode) -> Unit,
    onBiometricLockChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_settings)) },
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
        when (uiState) {
            UiState.Loading -> Box(contentModifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Column(
                modifier = contentModifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(uiState.error.messageRes()), textAlign = TextAlign.Center)
                OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.settings_retry)) }
            }
            is UiState.Success -> {
                val settings = uiState.data
                Column(contentModifier.verticalScroll(rememberScrollState())) {
                    SectionTitle(R.string.settings_section_appearance)
                    GroupTitle(R.string.settings_theme)
                    ThemeMode.entries.forEach { mode ->
                        RadioRow(stringResource(mode.labelRes()), settings.themeMode == mode) { onThemeChange(mode) }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))

                    SectionTitle(R.string.settings_section_units)
                    GroupTitle(R.string.settings_distance_unit)
                    DistanceUnit.entries.forEach { unit ->
                        RadioRow(stringResource(unit.labelRes()), settings.distanceUnit == unit) { onDistanceUnitChange(unit) }
                    }
                    GroupTitle(R.string.settings_default_transport)
                    TransportMode.entries.forEach { mode ->
                        RadioRow(stringResource(mode.labelRes()), settings.defaultTransportMode == mode) {
                            onTransportModeChange(mode)
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))

                    SectionTitle(R.string.settings_section_security)
                    SwitchRow(
                        title = stringResource(R.string.settings_biometric_lock),
                        hint = stringResource(R.string.settings_biometric_lock_hint),
                        checked = settings.biometricLockEnabled,
                        onCheckedChange = onBiometricLockChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun GroupTitle(@StringRes title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Cały wiersz jest klikalny i ma rolę RadioButton, więc czytnik ekranu czyta go jako jedną opcję. */
@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, modifier = Modifier.padding(start = 16.dp))
    }
}

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null, modifier = Modifier.padding(start = 16.dp))
    }
}

@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

@StringRes
private fun DistanceUnit.labelRes(): Int = when (this) {
    DistanceUnit.KILOMETERS -> R.string.settings_unit_km
    DistanceUnit.MILES -> R.string.settings_unit_mi
}

@StringRes
private fun TransportMode.labelRes(): Int = when (this) {
    TransportMode.DRIVING -> R.string.trip_mode_driving
    TransportMode.WALKING -> R.string.trip_mode_walking
    TransportMode.CYCLING -> R.string.trip_mode_cycling
}

@StringRes
private fun BiometricStatus.messageRes(): Int = when (this) {
    BiometricStatus.NO_HARDWARE -> R.string.settings_biometric_no_hardware
    BiometricStatus.NOT_ENROLLED -> R.string.settings_biometric_not_enrolled
    BiometricStatus.AVAILABLE, BiometricStatus.UNAVAILABLE -> R.string.settings_biometric_unavailable
}
