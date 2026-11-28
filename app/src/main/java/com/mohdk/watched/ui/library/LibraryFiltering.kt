package com.mohdk.watched.ui.library

import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.domain.model.WatchAvailability
import com.mohdk.watched.domain.model.WatchProvider

/** Decade a release year falls in, e.g. 1994 -> 1990. */
fun decadeOf(year: Int): Int = year / 10 * 10

/**
 * Apply the media type, genre, decade, language and service filters, the title query, and the sort order to a library
 * list. Pure, so the LibraryViewModel just calls it and it can be unit tested on its own.
 */
fun filterAndSort(
    source: List<UserMovie>,
    filter: LibraryFilter,
    query: String,
    sort: SortOrder,
    ascending: Boolean = sort.defaultAscending,
    availability: Map<MediaKey, WatchAvailability> = emptyMap(),
): List<UserMovie> {
    val q = query.trim()
    return source
        .filter { matchesFilter(it, filter) }
        .filter { matchesProviders(it, filter.providers, availability) }
        .filter { q.isBlank() || it.movie.title.contains(q, ignoreCase = true) }
        .sortedWith(comparatorFor(sort, ascending))
}

private fun matchesFilter(item: UserMovie, filter: LibraryFilter): Boolean {
    if (filter.type != null && item.movie.mediaType != filter.type) return false
    if (!item.movie.genres.containsAll(filter.genres)) return false
    if (filter.decade != null && item.movie.year?.let(::decadeOf) != filter.decade) return false
    if (filter.language != null && item.movie.language != filter.language) return false
    return true
}

private fun matchesProviders(
    item: UserMovie,
    wanted: Set<Int>,
    availability: Map<MediaKey, WatchAvailability>,
): Boolean = wanted.isEmpty() || availability[item.movie.key]?.included.orEmpty().any { it.id in wanted }

/** The services that include any of [items], most titles first, then by name. */
fun providersFor(items: List<UserMovie>, availability: Map<MediaKey, WatchAvailability>): List<WatchProvider> =
    items.flatMap { availability[it.movie.key]?.included.orEmpty() }
        .groupBy { it.id }
        .values
        .sortedWith(compareByDescending<List<WatchProvider>> { it.size }.thenBy { it.first().name.lowercase() })
        .map { it.first() }

/**
 * Sort comparator for each [SortOrder] in the given direction. Titles with nothing to sort on
 * (no watch date, no year) always go last, whichever way the list runs.
 */
fun comparatorFor(order: SortOrder, ascending: Boolean = order.defaultAscending): Comparator<UserMovie> =
    when (order) {
        SortOrder.DATE_ADDED -> byKey(ascending) { it.addedDate }
        SortOrder.WATCH_DATE -> byKey(ascending) { it.watchedDate }
        SortOrder.TITLE -> byKey(ascending) { it.movie.title.lowercase() }
        SortOrder.YEAR -> byKey(ascending) { it.movie.year }
    }

private fun <K : Comparable<K>> byKey(ascending: Boolean, key: (UserMovie) -> K?): Comparator<UserMovie> =
    Comparator { a, b ->
        val ka = key(a)
        val kb = key(b)
        when {
            ka == null && kb == null -> 0
            ka == null -> 1
            kb == null -> -1
            ascending -> ka.compareTo(kb)
            else -> kb.compareTo(ka)
        }
    }

/** The most recently watched titles, newest first, for the home carousel. */
fun recentlyWatched(watched: List<UserMovie>, limit: Int): List<UserMovie> =
    watched
        .filter { it.watchedDate != null }
        .sortedWith(
            compareByDescending<UserMovie> { it.watchedDate }
                .thenByDescending { it.addedDate }
                .thenByDescending { it.entryId },
        )
        .take(limit)
