package com.mohdk.watched.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mohdk.watched.domain.model.Status
import java.time.LocalDate

/**
 * The user's personal log entry for a movie — the heart of the app.
 *
 * A unique index on [tmdbId] enforces one entry per movie, which makes
 * "add a movie already in my list" an upsert (silent update) rather than a duplicate.
 * Deleting the snapshot cascades to its entry.
 */
@Entity(
    tableName = "user_entries",
    foreignKeys = [
        ForeignKey(
            entity = MovieSnapshotEntity::class,
            parentColumns = ["tmdbId"],
            childColumns = ["tmdbId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["tmdbId"], unique = true)],
)
data class UserEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tmdbId: Int,
    val status: Status,
    val watchedDate: LocalDate?,
    val userRating: Int?,
    val notes: String?,
    val addedDate: LocalDate,
)
