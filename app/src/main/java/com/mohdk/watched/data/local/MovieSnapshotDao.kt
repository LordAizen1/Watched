package com.mohdk.watched.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mohdk.watched.domain.model.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieSnapshotDao {

    @Upsert
    suspend fun upsert(snapshot: MovieSnapshotEntity)

    @Query("SELECT * FROM movie_snapshots WHERE tmdbId = :tmdbId AND mediaType = :mediaType")
    suspend fun getByKey(tmdbId: Int, mediaType: MediaType): MovieSnapshotEntity?

    @Query("SELECT * FROM movie_snapshots WHERE tmdbId = :tmdbId AND mediaType = :mediaType")
    fun observeByKey(tmdbId: Int, mediaType: MediaType): Flow<MovieSnapshotEntity?>
}
