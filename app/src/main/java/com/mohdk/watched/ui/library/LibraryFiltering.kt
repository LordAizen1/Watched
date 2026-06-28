package com.mohdk.watched.ui.library

import com.mohdk.watched.domain.model.UserMovie
import java.time.LocalDate

/**
 * Apply the active genre filter, the title query, and the sort order to a library list. Pure, so
 * the LibraryViewModel just calls it and it can be unit tested on its own.
 */
fun filterAndSort(
    source: List<UserMovie>,
    genre: String?,
    query: String,
    sort: SortOrder,
): List<UserMovie> {
    val q = query.trim()
    return source
        .filter { genre == null || genre in it.movie.genres }
        .filter { q.isBlank() || it.movie.title.contains(q, ignoreCase = true) }
        .sortedWith(comparatorFor(sort))
}

/** Sort comparator for each [SortOrder]. Unrated and unwatched titles sort to the bottom. */
fun comparatorFor(order: SortOrder): Comparator<UserMovie> = when (order) {
    SortOrder.DATE_ADDED -> compareByDescending { it.addedDate }
    SortOrder.WATCH_DATE -> compareByDescending { it.watchedDate ?: LocalDate.MIN }
    SortOrder.RATING -> compareByDescending { it.rating ?: -1 }
    SortOrder.TITLE -> compareBy { it.movie.title.lowercase() }
}
