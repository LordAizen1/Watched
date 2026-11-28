package com.mohdk.watched.ui.library

import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Profile
import com.mohdk.watched.domain.model.ShowInfo
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.domain.model.WatchProvider

/**
 * How the grid can be ordered. [defaultAscending] is the direction people expect first: newest
 * first for dates and years, A to Z for titles. The user can flip it from the sort menu.
 */
enum class SortOrder(val label: String, val defaultAscending: Boolean) {
    DATE_ADDED("Date added", false),
    WATCH_DATE("Watch date", false),
    TITLE("Title", true),
    YEAR("Release year", false),
}

/** Human wording for the direction of a sort: "A to Z" for titles, "Newest first" for the rest. */
fun SortOrder.directionLabel(ascending: Boolean): String = when (this) {
    SortOrder.TITLE -> if (ascending) "A to Z" else "Z to A"
    else -> if (ascending) "Oldest first" else "Newest first"
}

/** Only watched titles have a watch date, so that sort is only offered on the Watched tab. */
fun sortOptionsFor(tab: Status): List<SortOrder> =
    SortOrder.entries.filter { tab == Status.WATCHED || it != SortOrder.WATCH_DATE }

/**
 * The narrowing filters on the library grid. Genres combine with AND (a title must have every
 * selected genre), so picking Action and Sci-Fi gives titles that are both.
 */
data class LibraryFilter(
    val type: MediaType? = null,
    val genres: Set<String> = emptySet(),
    val decade: Int? = null,
    // Original language code ("hi", "ko"), or null for any language.
    val language: String? = null,
    // Service ids. A title passes if it is included on any one of them.
    val providers: Set<Int> = emptySet(),
) {
    val activeCount: Int
        get() = (if (type != null) 1 else 0) + genres.size + (if (decade != null) 1 else 0) +
            (if (language != null) 1 else 0) + providers.size
    val isActive: Boolean get() = activeCount > 0
}

data class LibraryUiState(
    val tab: Status = Status.WATCHED,
    val query: String = "",
    val filter: LibraryFilter = LibraryFilter(),
    // What the filter sheet can offer for the current tab (and media type).
    val availableGenres: List<String> = emptyList(),
    val availableDecades: List<Int> = emptyList(),
    // Language codes present in the tab, most common first.
    val availableLanguages: List<String> = emptyList(),
    // Streaming services carrying titles in the tab, the most useful first.
    val availableProviders: List<WatchProvider> = emptyList(),
    val sort: SortOrder = SortOrder.DATE_ADDED,
    val ascending: Boolean = SortOrder.DATE_ADDED.defaultAscending,
    // The last few titles watched, shown in the carousel on the Watched tab.
    val featured: List<UserMovie> = emptyList(),
    val grid: List<UserMovie> = emptyList(),
    // Episode facts by TV id, for the progress shown on the Watching tab.
    val shows: Map<Int, ShowInfo> = emptyMap(),
    // How many titles the tab holds before any search or filter, to tell "empty" from "no match".
    val tabTotal: Int = 0,
    val profile: Profile = Profile("Guest", null),
    // True only for the initial value, before the Room flows emit. The combine block flips it off,
    // so the grid can show skeletons on a cold open instead of an empty state.
    val isLoading: Boolean = true,
) {
    /** True when the user is filtering locally; the home sections collapse to just results. */
    val isSearching: Boolean get() = query.isNotBlank()

    /** The carousel is a landing view, so it steps aside as soon as the user narrows the list. */
    val showFeatured: Boolean
        get() = tab == Status.WATCHED && featured.isNotEmpty() && !isSearching && !filter.isActive
}
