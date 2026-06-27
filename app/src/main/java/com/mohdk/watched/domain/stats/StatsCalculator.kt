package com.mohdk.watched.domain.stats

import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.UserMovie
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Turns the raw watched list into the numbers the Stats screen shows. Pure: same inputs always
 * give the same [Stats], [today] is a parameter so a test can pin the date instead of reading the
 * clock. Ratings come in on the 1..10 half-star scale (see [UserMovie]).
 */
object StatsCalculator {

    private const val MONTHS = 12
    private const val TOP_GENRES = 6

    fun compute(
        watched: List<UserMovie>,
        watchlistCount: Int,
        today: LocalDate = LocalDate.now(),
    ): Stats {
        if (watched.isEmpty()) return Stats.EMPTY.copy(watchlist = watchlistCount)

        val movies = watched.count { it.movie.mediaType == MediaType.MOVIE }
        val shows = watched.count { it.movie.mediaType == MediaType.TV }

        // Last 12 months ending on the current one, oldest first. Months with nothing watched stay
        // in the list as zeroes so the chart keeps an even time axis.
        val watchedByMonth = watched.mapNotNull { it.watchedDate }
            .groupingBy { YearMonth.from(it) }
            .eachCount()
        val thisMonth = YearMonth.from(today)
        val perMonth = (MONTHS - 1 downTo 0).map { back ->
            val ym = thisMonth.minusMonths(back.toLong())
            MonthCount(
                label = ym.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                count = watchedByMonth[ym] ?: 0,
            )
        }

        val topGenres = watched.flatMap { it.movie.genres }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(TOP_GENRES)
            .map { GenreCount(it.key, it.value) }

        // One bucket per half star (0.5 .. 5.0), built from the stored 1..10 ratings.
        val ratingCounts = watched.mapNotNull { it.rating }.groupingBy { it }.eachCount()
        val ratingBuckets = (1..10).map { units ->
            RatingBucket(stars = units / 2f, count = ratingCounts[units] ?: 0)
        }

        return Stats(
            thisYear = watched.count { it.watchedDate?.year == today.year },
            allTimeWatched = watched.size,
            watchlist = watchlistCount,
            movies = movies,
            shows = shows,
            perMonth = perMonth,
            topGenres = topGenres,
            ratingBuckets = ratingBuckets,
        )
    }
}
