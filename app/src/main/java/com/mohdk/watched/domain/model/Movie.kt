package com.mohdk.watched.domain.model

import java.time.LocalDate

/**
 * Title facts sourced from TMDB (a movie or a TV show). In the app these come from a
 * locally cached [com.mohdk.watched.data.local.MovieSnapshotEntity] so they render offline.
 */
data class Movie(
    val tmdbId: Int,
    val mediaType: MediaType,
    val title: String,
    val year: Int?,
    val posterPath: String?,
    val synopsis: String?,
    val genres: List<String>,
    // ISO 639-1 code of the original language from TMDB ("en", "hi", "ko"). Null until known.
    val language: String? = null,
) {
    val key: MediaKey get() = MediaKey(tmdbId, mediaType)
}

/**
 * A movie the user has logged: the [movie] facts joined with the personal layer
 * (status and dates). This is the unit the UI renders in Library and Detail.
 */
data class UserMovie(
    val entryId: Long,
    val movie: Movie,
    val status: Status,
    val watchedDate: LocalDate?,
    val addedDate: LocalDate,
    // Series only: the last episode finished. Null until the user logs one.
    val progress: Progress? = null,
)
