package com.mohdk.watched.data.local

import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import java.time.LocalDate

/**
 * A user entry joined with its cached snapshot, flattened. We join explicitly on
 * (tmdbId, mediaType) rather than using @Relation, because @Relation matches a single
 * column and our key is composite.
 */
data class UserMovieView(
    val entryId: Long,
    val status: Status,
    val watchedDate: LocalDate?,
    val addedDate: LocalDate,
    val tmdbId: Int,
    val mediaType: MediaType,
    val title: String,
    val year: Int?,
    val posterPath: String?,
    val synopsis: String?,
    val genres: List<String>,
    val originalLanguage: String?,
    val progressSeason: Int?,
    val progressEpisode: Int?,
)

/** Lightweight key + status, used to light up the add buttons on search results. */
data class EntryStatus(
    val tmdbId: Int,
    val mediaType: MediaType,
    val status: Status,
)
