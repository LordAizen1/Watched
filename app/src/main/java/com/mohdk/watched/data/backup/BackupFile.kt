package com.mohdk.watched.data.backup

import kotlinx.serialization.Serializable

/**
 * The shape of a backup file. It holds what only the user knows (which titles, which list, dates,
 * episode progress, name) plus enough title facts to show the library offline straight away.
 * Episode counts and streaming services are left out because the app fetches them again.
 *
 * Bump [BACKUP_VERSION] if a change would make older builds read a file wrongly.
 */
@Serializable
data class BackupFile(
    // Marks the file as ours, so a random JSON file is rejected instead of importing nothing.
    val app: String,
    val version: Int,
    val name: String? = null,
    val titles: List<BackupTitle>,
)

@Serializable
data class BackupTitle(
    val tmdbId: Int,
    val mediaType: String,
    val status: String,
    // Dates are ISO text, like "2026-11-28".
    val addedDate: String,
    val watchedDate: String? = null,
    val progressSeason: Int? = null,
    val progressEpisode: Int? = null,
    val title: String,
    val year: Int? = null,
    val posterPath: String? = null,
    val synopsis: String? = null,
    val genres: List<String> = emptyList(),
    val language: String? = null,
)

const val BACKUP_APP = "watched"
const val BACKUP_VERSION = 1
