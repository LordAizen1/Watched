package com.mohdk.watched.domain.stats

/**
 * Everything the Stats screen draws, computed once from the watched list. Kept as plain data so
 * the calculation is pure and easy to unit test, with no Android or Compose types in sight.
 */
data class Stats(
    val thisYear: Int,
    val allTimeWatched: Int,
    val watchlist: Int,
    val movies: Int,
    val shows: Int,
    val perMonth: List<MonthCount>,
    val topGenres: List<GenreCount>,
    val ratingBuckets: List<RatingBucket>,
) {
    val isEmpty: Boolean get() = allTimeWatched == 0

    companion object {
        val EMPTY = Stats(0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList())
    }
}

/** One bar of the per-month chart. [label] is a short month name like "Jan". */
data class MonthCount(val label: String, val count: Int)

/** One row of the top-genres list. */
data class GenreCount(val genre: String, val count: Int)

/** One bar of the rating chart. [stars] is the half-star value, 0.5 through 5.0. */
data class RatingBucket(val stars: Float, val count: Int)
