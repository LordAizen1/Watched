package com.mohdk.watched.ui.library

import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.ShowInfo
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.domain.progress.EpisodeTracker
import com.mohdk.watched.domain.progress.ShowStanding
import com.mohdk.watched.ui.components.PosterProgress
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * What a card in the Watching list shows for a series: position and progress
 * bar. Null for movies, which have no episodes to track.
 */
fun posterProgress(item: UserMovie, show: ShowInfo?, today: LocalDate = LocalDate.now()): PosterProgress? {
    if (item.movie.mediaType != MediaType.TV) return null
    val progress = item.progress ?: Progress.START
    val aired = EpisodeTracker.airedSeasons(show, today)
    val total = EpisodeTracker.totalCount(aired)
    val fraction = if (total > 0) EpisodeTracker.watchedCount(progress, aired).toFloat() / total else null

    val label = when (val standing = EpisodeTracker.standing(progress, show, today)) {
        ShowStanding.InProgress -> EpisodeTracker.label(progress)
        is ShowStanding.CaughtUp -> standing.nextAirDate?.let { "Next ${it.format(shortDate)}" } ?: "Caught up"
        ShowStanding.Finished -> "Finished"
    }
    return PosterProgress(label, fraction)
}

private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
