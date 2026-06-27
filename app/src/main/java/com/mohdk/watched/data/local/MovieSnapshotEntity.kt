package com.mohdk.watched.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Locally cached snapshot of TMDB movie facts. Snapshotting (rather than storing
 * only a tmdbId and re-fetching) is what lets the library render fully offline.
 * [cachedAt] is recorded so a refresh policy can be added later without a migration.
 */
@Entity(tableName = "movie_snapshots")
data class MovieSnapshotEntity(
    @PrimaryKey val tmdbId: Int,
    val title: String,
    val year: Int?,
    val posterPath: String?,
    val synopsis: String?,
    val genres: List<String>,
    val cachedAt: Long,
)
