package com.mohdk.watched.domain.progress

import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.Season
import com.mohdk.watched.domain.model.ShowInfo
import java.time.LocalDate

/** Where a series stands relative to what has aired. */
sealed interface ShowStanding {
    /** There is another episode to watch (or we do not know the episode counts yet). */
    data object InProgress : ShowStanding

    /** Watched everything aired so far, and the show is still going. */
    data class CaughtUp(val nextAirDate: LocalDate?) : ShowStanding

    /** Watched everything, and the show is over. */
    data object Finished : ShowStanding
}

/**
 * Episode arithmetic for series progress. Pure, with today passed in, so it can be tested.
 *
 * Every function takes the list from [airedSeasons]. An empty list means the counts are unknown
 * (never fetched, or TMDB has none), and then nothing is capped: the user can still count up.
 */
object EpisodeTracker {

    /**
     * The numbered seasons (no specials) with each count cut down to what has actually aired.
     * Seasons with nothing aired are left out.
     */
    fun airedSeasons(show: ShowInfo?, today: LocalDate = LocalDate.now()): List<Season> {
        if (show == null) return emptyList()
        val numbered = show.seasons.filter { it.number > 0 }.sortedBy { it.number }
        val last = show.lastAired?.takeIf { it.season > 0 }
        val aired = if (last != null) {
            numbered.mapNotNull { season ->
                when {
                    season.number < last.season -> season
                    season.number == last.season ->
                        season.copy(episodeCount = minOf(season.episodeCount, last.episode))
                    else -> null
                }
            }
        } else {
            // No usable "last aired" episode (it can be a special): go by season air dates.
            numbered.filter { it.airDate != null && !it.airDate.isAfter(today) }
        }
        return aired.filter { it.episodeCount > 0 }
    }

    /** The progress after watching one more episode, or null when there is nothing left to watch. */
    fun next(progress: Progress, aired: List<Season>): Progress? {
        if (aired.isEmpty()) return progress.copy(episode = progress.episode + 1)
        val current = aired.firstOrNull { it.number == progress.season }
        if (current != null && progress.episode < current.episodeCount) {
            return progress.copy(episode = progress.episode + 1)
        }
        return aired.firstOrNull { it.number > progress.season }?.let { Progress(it.number, 1) }
    }

    /** How many aired episodes are behind the user. */
    fun watchedCount(progress: Progress, aired: List<Season>): Int =
        aired.sumOf { season ->
            when {
                season.number < progress.season -> season.episodeCount
                season.number == progress.season -> minOf(progress.episode, season.episodeCount)
                else -> 0
            }
        }

    fun totalCount(aired: List<Season>): Int = aired.sumOf { it.episodeCount }

    fun standing(progress: Progress, show: ShowInfo?, today: LocalDate = LocalDate.now()): ShowStanding {
        val aired = airedSeasons(show, today)
        if (show == null || aired.isEmpty() || next(progress, aired) != null) return ShowStanding.InProgress
        if (show.ended) return ShowStanding.Finished
        // A cached "next episode" date that has already passed is out of date, so do not show it.
        return ShowStanding.CaughtUp(show.nextToAir?.airDate?.takeUnless { it.isBefore(today) })
    }

    /** Step to the previous or next season by hand. A season change lands on its first episode. */
    fun stepSeason(progress: Progress, delta: Int, aired: List<Season>): Progress {
        if (aired.isEmpty()) {
            val season = (progress.season + delta).coerceAtLeast(1)
            return if (season == progress.season) progress else Progress(season, 1)
        }
        val target = if (delta > 0) {
            aired.firstOrNull { it.number > progress.season }
        } else {
            aired.lastOrNull { it.number < progress.season }
        }
        return target?.let { Progress(it.number, 1) } ?: progress
    }

    /** One episode forward, rolling into the next season. Unchanged when nothing is left. */
    fun forward(progress: Progress, aired: List<Season>): Progress = next(progress, aired) ?: progress

    /** One episode back, returning to the end of the previous season from a season's first episode. */
    fun back(progress: Progress, aired: List<Season>): Progress {
        if (progress.episode > 1) return progress.copy(episode = progress.episode - 1)
        val earlier = aired.lastOrNull { it.number < progress.season }
        if (earlier != null) return Progress(earlier.number, earlier.episodeCount)
        // Nothing before this: the first season can go back to 0 ("not started"). With unknown
        // counts a later season stays at 1, as we cannot tell where the one before it ends.
        val atStart = progress.season <= (aired.firstOrNull()?.number ?: 1)
        return if (atStart) progress.copy(episode = 0) else progress
    }

    /** Short text for a position: "S2 · E5", or "Not started". */
    fun label(progress: Progress): String =
        if (progress.episode <= 0) "Not started" else "S${progress.season} · E${progress.episode}"
}
