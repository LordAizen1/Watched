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
) {
    val key: MediaKey get() = MediaKey(tmdbId, mediaType)
}

/**
 * A movie the user has logged: the [movie] facts joined with the personal layer
 * (status, rating, notes, dates). This is the unit the UI renders in Library
 * and Detail.
 *
 * [rating] is stored on a 1..10 scale where each half-star counts as 1 unit, so a
 * 4.5-star rating is 9. The UI divides by 2 for display. Keeps full precision
 * without a float.
 */
data class UserMovie(
    val entryId: Long,
    val movie: Movie,
    val status: Status,
    val watchedDate: LocalDate?,
    val rating: Int?,
    val notes: String?,
    val addedDate: LocalDate,
)
