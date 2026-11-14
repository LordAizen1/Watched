package com.mohdk.watched.data.local

import androidx.room.Entity
import com.mohdk.watched.domain.model.MediaType

/**
 * Locally cached snapshot of TMDB title facts (movie or show). Snapshotting (rather than
 * storing only an id and re-fetching) is what lets the library render fully offline.
 * The primary key is the (tmdbId, mediaType) pair because movie and tv ids can collide.
 * [cachedAt] is recorded so a refresh policy can be added later without a migration.
 */
@Entity(tableName = "movie_snapshots", primaryKeys = ["tmdbId", "mediaType"])
data class MovieSnapshotEntity(
    val tmdbId: Int,
    val mediaType: MediaType,
    val title: String,
    val year: Int?,
    val posterPath: String?,
    val synopsis: String?,
    val genres: List<String>,
    val cachedAt: Long,
    // Original language code from TMDB. Null = not fetched yet (filled in later), blank = TMDB has none.
    val originalLanguage: String?,
)
