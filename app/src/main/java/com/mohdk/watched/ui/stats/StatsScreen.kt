package com.mohdk.watched.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.domain.stats.Stats
import java.time.LocalDate
import com.mohdk.watched.ui.components.ColumnChart
import com.mohdk.watched.ui.components.EmphasisText
import com.mohdk.watched.ui.components.EmptyState
import com.mohdk.watched.ui.components.HorizontalBarList
import com.mohdk.watched.ui.components.StatCard
import com.mohdk.watched.ui.theme.InstrumentSerif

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

    // Placeholder where the animated icon will go: a famous line, rotated daily.
    QuoteCard()
}

@Composable
private fun QuoteCard() {
    val quote = remember { QUOTES[LocalDate.now().dayOfYear % QUOTES.size] }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Quote of the day",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "“${quote.line}”",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = InstrumentSerif,
                    fontStyle = FontStyle.Italic,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = quote.source,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        }
    }
}

private data class MovieQuote(val line: String, val source: String)

// Short, widely known one-liners, each credited to the film or series it is from.
private val QUOTES = listOf(
    MovieQuote("Why so serious?", "The Dark Knight"),
    MovieQuote("May the Force be with you.", "Star Wars"),
    MovieQuote("I'll be back.", "The Terminator"),
    MovieQuote("Here's looking at you, kid.", "Casablanca"),
    MovieQuote("Winter is coming.", "Game of Thrones"),
    MovieQuote("To infinity and beyond!", "Toy Story"),
    MovieQuote("Just keep swimming.", "Finding Nemo"),
    MovieQuote("This is the way.", "The Mandalorian"),
    MovieQuote("Wakanda forever.", "Black Panther"),
    MovieQuote("Say hello to my little friend.", "Scarface"),
)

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
