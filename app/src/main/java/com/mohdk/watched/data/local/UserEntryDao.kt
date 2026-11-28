package com.mohdk.watched.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import kotlinx.coroutines.flow.Flow

@Dao
interface UserEntryDao {

    @Upsert
    suspend fun upsert(entry: UserEntryEntity): Long

    @Query(
        """
        SELECT e.id AS entryId, e.status AS status, e.watchedDate AS watchedDate,
               e.addedDate AS addedDate,
               e.progressSeason AS progressSeason, e.progressEpisode AS progressEpisode,
               s.tmdbId AS tmdbId, s.mediaType AS mediaType, s.title AS title,
               s.year AS year, s.posterPath AS posterPath, s.synopsis AS synopsis, s.genres AS genres,
               s.originalLanguage AS originalLanguage
        FROM user_entries e
        INNER JOIN movie_snapshots s ON e.tmdbId = s.tmdbId AND e.mediaType = s.mediaType
        WHERE e.status = :status
        ORDER BY e.addedDate DESC
        """,
    )
    fun observeByStatus(status: Status): Flow<List<UserMovieView>>

    @Query(
        """
        SELECT e.id AS entryId, e.status AS status, e.watchedDate AS watchedDate,
               e.addedDate AS addedDate,
               e.progressSeason AS progressSeason, e.progressEpisode AS progressEpisode,
               s.tmdbId AS tmdbId, s.mediaType AS mediaType, s.title AS title,
               s.year AS year, s.posterPath AS posterPath, s.synopsis AS synopsis, s.genres AS genres,
               s.originalLanguage AS originalLanguage
        FROM user_entries e
        INNER JOIN movie_snapshots s ON e.tmdbId = s.tmdbId AND e.mediaType = s.mediaType
        WHERE e.id = :id
        """,
    )
    fun observeById(id: Long): Flow<UserMovieView?>

    @Query(
        """
        SELECT e.id AS entryId, e.status AS status, e.watchedDate AS watchedDate,
               e.addedDate AS addedDate,
               e.progressSeason AS progressSeason, e.progressEpisode AS progressEpisode,
               s.tmdbId AS tmdbId, s.mediaType AS mediaType, s.title AS title,
               s.year AS year, s.posterPath AS posterPath, s.synopsis AS synopsis, s.genres AS genres,
               s.originalLanguage AS originalLanguage
        FROM user_entries e
        INNER JOIN movie_snapshots s ON e.tmdbId = s.tmdbId AND e.mediaType = s.mediaType
        WHERE e.tmdbId = :tmdbId AND e.mediaType = :mediaType
        """,
    )
    fun observeByKey(tmdbId: Int, mediaType: MediaType): Flow<UserMovieView?>

    @Query("SELECT tmdbId, mediaType, status FROM user_entries")
    fun observeStatuses(): Flow<List<EntryStatus>>

    @Query("SELECT * FROM user_entries WHERE tmdbId = :tmdbId AND mediaType = :mediaType")
    suspend fun getByKey(tmdbId: Int, mediaType: MediaType): UserEntryEntity?

    @Query("SELECT * FROM user_entries WHERE id = :id")
    suspend fun getById(id: Long): UserEntryEntity?

    /** TV ids of the series in the Watching list, the ones whose episode facts need to be fresh. */
    @Query("SELECT tmdbId FROM user_entries WHERE status = 'WATCHING' AND mediaType = 'TV'")
    suspend fun getWatchingShowIds(): List<Int>

    @Query("SELECT * FROM user_entries ORDER BY id")
    suspend fun getAll(): List<UserEntryEntity>

    @Query("DELETE FROM user_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}
