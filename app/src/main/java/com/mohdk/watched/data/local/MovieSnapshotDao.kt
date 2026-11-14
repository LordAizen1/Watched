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

    /** Logged titles whose language has not been fetched yet (titles saved before it was stored). */
    @Query(
        """
        SELECT * FROM movie_snapshots s
        WHERE s.originalLanguage IS NULL
          AND EXISTS (SELECT 1 FROM user_entries e WHERE e.tmdbId = s.tmdbId AND e.mediaType = s.mediaType)
        """,
    )
    suspend fun getMissingLanguage(): List<MovieSnapshotEntity>

    @Query("UPDATE movie_snapshots SET originalLanguage = :language WHERE tmdbId = :tmdbId AND mediaType = :mediaType")
    suspend fun updateLanguage(tmdbId: Int, mediaType: MediaType, language: String)

    @Query("SELECT * FROM movie_snapshots WHERE tmdbId = :tmdbId AND mediaType = :mediaType")
    fun observeByKey(tmdbId: Int, mediaType: MediaType): Flow<MovieSnapshotEntity?>
}
