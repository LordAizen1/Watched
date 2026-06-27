package com.mohdk.watched.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.domain.stats.Stats
import com.mohdk.watched.ui.components.ColumnChart
import com.mohdk.watched.ui.components.EmphasisText
import com.mohdk.watched.ui.components.EmptyState
import com.mohdk.watched.ui.components.HorizontalBarList
import com.mohdk.watched.ui.components.StatCard

@Composable
fun StatsScreen(
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        EmphasisText(
            text = "Your Stats",
            emphasize = "Stats",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
        )

        when {
            ui.isLoading -> Unit // Brief, the Room flows emit almost immediately.
            ui.stats.isEmpty -> EmptyState(
                title = "Nothing to chart yet",
                subtitle = "Log a few watched movies and shows, then your patterns show up here.",
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                StatsContent(ui.stats)
            }
        }
    }
}

@Composable
private fun StatsContent(stats: Stats) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatCard("This year", stats.thisYear, Modifier.weight(1f))
        StatCard("All time", stats.allTimeWatched, Modifier.weight(1f))
        StatCard("Watchlist", stats.watchlist, Modifier.weight(1f))
    }

    Text(
        text = "${stats.movies} movies  ·  ${stats.shows} shows",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Section(title = "Watched per month") {
        ColumnChart(data = stats.perMonth.map { it.label to it.count })
    }

    if (stats.topGenres.isNotEmpty()) {
        Section(title = "Top genres") {
            HorizontalBarList(data = stats.topGenres.map { it.genre to it.count })
        }
    }

    if (stats.ratingBuckets.any { it.count > 0 }) {
        Section(title = "Rating distribution") {
            ColumnChart(
                // Only label the whole-star bars so the 10 half-star columns stay readable.
                data = stats.ratingBuckets.map { bucket ->
                    val label = if (bucket.stars % 1f == 0f) bucket.stars.toInt().toString() else ""
                    label to bucket.count
                },
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        content()
    }
}
