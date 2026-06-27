package com.mohdk.watched.domain.stats

import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.time.LocalDate
import org.junit.Test

class StatsCalculatorTest {

    // A fixed "now" so the month axis and the this-year count are deterministic.
    private val today = LocalDate.of(2026, 6, 27)

    private fun watched(
        id: Long,
        type: MediaType,
        genres: List<String>,
        date: LocalDate?,
        rating: Int?,
    ) = UserMovie(
        entryId = id,
        movie = Movie(
            tmdbId = id.toInt(),
            mediaType = type,
            title = "title $id",
            year = 2020,
            posterPath = null,
            synopsis = null,
            genres = genres,
        ),
        status = Status.WATCHED,
        watchedDate = date,
        rating = rating,
        notes = null,
        addedDate = LocalDate.of(2026, 1, 1),
    )

    private val sample = listOf(
        watched(1, MediaType.MOVIE, listOf("Action", "Sci-Fi"), LocalDate.of(2026, 6, 10), rating = 9),
        watched(2, MediaType.MOVIE, listOf("Action", "Sci-Fi"), LocalDate.of(2026, 5, 1), rating = 10),
        watched(3, MediaType.TV, listOf("Drama"), LocalDate.of(2025, 12, 1), rating = 6),
        // Watched but with no date and no rating: counts in totals, excluded from month and rating charts.
        watched(4, MediaType.TV, listOf("Action", "Drama"), date = null, rating = null),
    )

    @Test
    fun `empty list yields empty stats but keeps the watchlist count`() {
        val stats = StatsCalculator.compute(watched = emptyList(), watchlistCount = 5, today = today)

        assertTrue(stats.isEmpty)
        assertEquals(0, stats.allTimeWatched)
        assertEquals(5, stats.watchlist)
    }

    @Test
    fun `totals split movies, shows, this year and all time`() {
        val stats = StatsCalculator.compute(sample, watchlistCount = 3, today = today)

        assertEquals(4, stats.allTimeWatched)
        assertEquals(3, stats.watchlist)
        assertEquals(2, stats.movies)
        assertEquals(2, stats.shows)
        // Items 1 and 2 are dated in 2026; item 3 is 2025, item 4 has no date.
        assertEquals(2, stats.thisYear)
    }

    @Test
    fun `per month covers a full 12 month window with empty months kept`() {
        val stats = StatsCalculator.compute(sample, watchlistCount = 0, today = today)

        assertEquals(12, stats.perMonth.size)
        // Only the three dated items land in a bucket; the undated one is dropped.
        assertEquals(3, stats.perMonth.sumOf { it.count })
        // Window is 2025-07 (index 0) through 2026-06 (index 11).
        assertEquals(1, stats.perMonth[11].count) // 2026-06
        assertEquals(1, stats.perMonth[10].count) // 2026-05
        assertEquals(1, stats.perMonth[5].count)  // 2025-12
        assertEquals(0, stats.perMonth[0].count)  // 2025-07, nothing watched
    }

    @Test
    fun `top genres rank by count, breaking ties alphabetically`() {
        val stats = StatsCalculator.compute(sample, watchlistCount = 0, today = today)

        // Action appears 3 times; Drama and Sci-Fi tie at 2, so Drama sorts first.
        assertEquals(listOf("Action", "Drama", "Sci-Fi"), stats.topGenres.map { it.genre })
        assertEquals(listOf(3, 2, 2), stats.topGenres.map { it.count })
    }

    @Test
    fun `rating buckets place each rating on its half star`() {
        val stats = StatsCalculator.compute(sample, watchlistCount = 0, today = today)

        assertEquals(10, stats.ratingBuckets.size)
        // Stored ratings 9, 10, 6 map to 4.5, 5.0 and 3.0 stars; the unrated item is ignored.
        assertEquals(1, stats.ratingBuckets.first { it.stars == 4.5f }.count)
        assertEquals(1, stats.ratingBuckets.first { it.stars == 5.0f }.count)
        assertEquals(1, stats.ratingBuckets.first { it.stars == 3.0f }.count)
        assertEquals(0, stats.ratingBuckets.first { it.stars == 0.5f }.count)
    }
}
