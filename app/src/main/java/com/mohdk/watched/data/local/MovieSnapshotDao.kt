package com.mohdk.watched.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface MovieSnapshotDao {

    @Upsert
    suspend fun upsert(snapshot: MovieSnapshotEntity)

    @Query("SELECT * FROM movie_snapshots WHERE tmdbId = :tmdbId")
    suspend fun getById(tmdbId: Int): MovieSnapshotEntity?
}
