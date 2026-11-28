package com.mohdk.watched.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.ShowInfo
import com.mohdk.watched.domain.progress.EpisodeTracker
import com.mohdk.watched.domain.progress.ShowStanding
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Episode tracking for a series in the Watching list: where you are, how far through the aired
 * episodes, and minus/plus steppers for the season and episode.
 */
@Composable
fun ProgressSection(
    progress: Progress,
    show: ShowInfo?,
    onSetProgress: (Progress) -> Unit,
) {
    val aired = EpisodeTracker.airedSeasons(show)
    val total = EpisodeTracker.totalCount(aired)
    val standing = EpisodeTracker.standing(progress, show)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = EpisodeTracker.label(progress),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            if (total > 0) {
                val watched = EpisodeTracker.watchedCount(progress, aired)
                LinearProgressIndicator(
                    progress = { watched.toFloat() / total },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "$watched of $total aired episodes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = "No episode counts yet. They load when you are online.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val note = when (standing) {
                ShowStanding.InProgress -> null
                is ShowStanding.CaughtUp -> standing.nextAirDate
                    ?.let { "You're caught up. Next episode on ${it.format(longDate)}." }
                    ?: "You're caught up."
                ShowStanding.Finished -> "You've watched the whole show."
            }
            note?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Stepper(
                label = "Season",
                value = progress.season,
                previous = EpisodeTracker.stepSeason(progress, -1, aired),
                next = EpisodeTracker.stepSeason(progress, 1, aired),
                current = progress,
                onSet = onSetProgress,
            )
            Stepper(
                label = "Episode",
                value = progress.episode,
                previous = EpisodeTracker.back(progress, aired),
                next = EpisodeTracker.forward(progress, aired),
                current = progress,
                onSet = onSetProgress,
            )
        }
    }
}

/** A labelled minus / value / plus row. A button is disabled when it would change nothing. */
@Composable
private fun Stepper(
    label: String,
    value: Int,
    previous: Progress,
    next: Progress,
    current: Progress,
    onSet: (Progress) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(onClick = { onSet(previous) }, enabled = previous != current) {
            Icon(Icons.Filled.Remove, contentDescription = "Previous ${label.lowercase()}")
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 48.dp),
        )
        FilledTonalIconButton(onClick = { onSet(next) }, enabled = next != current) {
            Icon(Icons.Filled.Add, contentDescription = "Next ${label.lowercase()}")
        }
    }
}

private val longDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
