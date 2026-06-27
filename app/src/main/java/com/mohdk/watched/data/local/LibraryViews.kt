package com.mohdk.watched.data.local

import androidx.room.Embedded
import androidx.room.Relation
import com.mohdk.watched.domain.model.Status

/** A user entry joined with its cached movie snapshot. Room fills [snapshot] via the
 *  shared tmdbId, so reads return the full picture the UI needs in one query. */
data class UserEntryWithSnapshot(
    @Embedded val entry: UserEntryEntity,
    @Relation(parentColumn = "tmdbId", entityColumn = "tmdbId")
    val snapshot: MovieSnapshotEntity,
)

/** Lightweight tmdbId to status pair, used to light up the add buttons on search results. */
data class EntryStatus(
    val tmdbId: Int,
    val status: Status,
)
