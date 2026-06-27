package com.mohdk.watched.domain.model

/**
 * Everything the detail screen needs for one title: the [movie] facts (always present, from the
 * TMDB snapshot) plus the user's [entry] for it, or null when the title is not in the library yet.
 * This is what lets a search result and a logged item share the same L2 screen.
 */
data class TitleDetail(
    val movie: Movie,
    val entry: UserMovie?,
)
