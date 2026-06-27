package com.mohdk.watched.ui.mymovies

import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie

enum class SortOrder(val label: String) {
    DATE_ADDED("Date added"),
    WATCH_DATE("Watch date"),
    RATING("Rating"),
    TITLE("Title"),
}

data class MyMoviesUiState(
    val tab: Status = Status.WATCHED,
    val query: String = "",
    val genres: List<String> = emptyList(),
    val selectedGenre: String? = null,
    val sort: SortOrder = SortOrder.DATE_ADDED,
    val featured: List<UserMovie> = emptyList(),
    val grid: List<UserMovie> = emptyList(),
) {
    /** True when the user is filtering locally; the home sections collapse to just results. */
    val isSearching: Boolean get() = query.isNotBlank()
}
