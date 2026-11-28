package com.mohdk.watched.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import java.time.LocalDate

/**
 * The user's personal log entry for a title, the heart of the app.
 *
 * A unique index on (tmdbId, mediaType) enforces one entry per title, which makes
 * "add a title already in my list" an upsert (silent update) rather than a duplicate.
 * Deleting the snapshot cascades to its entry.
 */
@Entity(
    tableName = "user_entries",
    foreignKeys = [
        ForeignKey(
            entity = MovieSnapshotEntity::class,
            parentColumns = ["tmdbId", "mediaType"],
            childColumns = ["tmdbId", "mediaType"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["tmdbId", "mediaType"], unique = true)],
)
data class UserEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tmdbId: Int,
    val mediaType: MediaType,
    val status: Status,
    val watchedDate: LocalDate?,
    val addedDate: LocalDate,
    // Series progress (last episode finished). Both null until the user logs one.
    val progressSeason: Int? = null,
    val progressEpisode: Int? = null,
)
