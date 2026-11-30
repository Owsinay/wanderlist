package com.wanderlist.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wanderlist.R
import com.wanderlist.domain.model.CategoryStatistics
import com.wanderlist.domain.model.RecentVisit
import com.wanderlist.domain.model.Statistics
import com.wanderlist.ui.components.UiState
import com.wanderlist.ui.components.categoryIcon
import com.wanderlist.ui.components.messageRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun StatsScreen(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatsContent(uiState, onSettingsClick, viewModel::retry, modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatsContent(
    uiState: UiState<Statistics>,
    onSettingsClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_stats)) },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.screen_settings))
                    }
                },
            )
        },
    ) { padding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
        when (uiState) {
            UiState.Loading -> Box(contentModifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> CenteredMessage(contentModifier, stringResource(uiState.error.messageRes())) {
                OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.stats_retry)) }
            }
            is UiState.Success -> if (uiState.data.totalPlaces == 0) {
                CenteredMessage(contentModifier, stringResource(R.string.stats_empty_title), stringResource(R.string.stats_empty_hint)) {
                    Icon(Icons.Outlined.BarChart, contentDescription = null, modifier = Modifier.size(48.dp))
                }
            } else {
                StatsList(uiState.data, contentModifier)
            }
        }
    }
}

@Composable
private fun CenteredMessage(
    modifier: Modifier,
    title: String,
    hint: String? = null,
    extra: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        extra()
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun StatsList(stats: Statistics, modifier: Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ProgressCard(stats)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CounterCard(stringResource(R.string.stats_visited), stats.visitedPlaces.toString(), Modifier.weight(1f))
            CounterCard(stringResource(R.string.stats_want_to_visit), stats.wantToVisitPlaces.toString(), Modifier.weight(1f))
            CounterCard(
                stringResource(R.string.stats_average_rating),
                stats.averageRating?.let { stringResource(R.string.stats_average_rating_value, formatRating(it)) }
                    ?: stringResource(R.string.stats_average_rating_none),
                Modifier.weight(1f),
            )
        }
        SectionTitle(stringResource(R.string.stats_categories_title))
        if (stats.visitedCategories.isEmpty()) {
            Text(stringResource(R.string.stats_categories_empty), style = MaterialTheme.typography.bodyMedium)
        } else {
            Column {
                stats.visitedCategories.forEach { CategoryRow(it) }
            }
        }
        SectionTitle(stringResource(R.string.stats_recent_title))
        if (stats.recentVisits.isEmpty()) {
            Text(stringResource(R.string.stats_recent_empty), style = MaterialTheme.typography.bodyMedium)
        } else {
            Column {
                stats.recentVisits.forEach { RecentVisitRow(it) }
            }
        }
    }
}

@Composable
private fun ProgressCard(stats: Statistics) {
    val description = stringResource(R.string.stats_progress_description, stats.completionPercent)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = description },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.stats_progress_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.stats_progress_percent, stats.completionPercent),
                style = MaterialTheme.typography.displaySmall,
            )
            LinearProgressIndicator(
                progress = { stats.completionPercent / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(R.string.stats_progress_summary, stats.visitedPlaces, stats.totalPlaces),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun CounterCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun CategoryRow(item: CategoryStatistics) {
    val name = item.category?.name ?: stringResource(R.string.stats_category_none)
    val tint = item.category?.let { Color(it.color) } ?: MaterialTheme.colorScheme.onSurfaceVariant
    ListItem(
        leadingContent = { Icon(categoryIcon(item.category?.iconKey), contentDescription = null, tint = tint) },
        headlineContent = { Text(name) },
        trailingContent = { Text(stringResource(R.string.stats_category_count, item.visitedPlaces, item.totalPlaces)) },
    )
}

@Composable
private fun RecentVisitRow(item: RecentVisit) {
    val ratingDescription = stringResource(R.string.stats_recent_rating, item.visit.rating)
    ListItem(
        headlineContent = { Text(item.placeName) },
        supportingContent = { Text(formatDate(item.visit.date)) },
        trailingContent = {
            Text(
                "★ ${item.visit.rating}/5",
                modifier = Modifier.semantics { contentDescription = ratingDescription },
            )
        },
    )
}

private fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

/** Jedno miejsce po przecinku, np. „4,3” (zgodnie z językiem urządzenia). */
private fun formatRating(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)
