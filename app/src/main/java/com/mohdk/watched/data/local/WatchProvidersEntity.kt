package com.mohdk.watched.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Query
import androidx.room.Upsert
import com.mohdk.watched.domain.model.MediaType
import kotlinx.coroutines.flow.Flow

/**
 * Cached "where to watch" answer for one title, so it shows offline and the library can be
 * filtered by service. [data] is TMDB's block for [region], kept as JSON.
 */
@Entity(tableName = "watch_providers", primaryKeys = ["tmdbId", "mediaType"])
data class WatchProvidersEntity(
    val tmdbId: Int,
    val mediaType: MediaType,
    val region: String,
    val data: String,
    val fetchedAt: Long,
)

@Dao
interface WatchProvidersDao {

    @Upsert
    suspend fun upsert(row: WatchProvidersEntity)

    @Query("SELECT * FROM watch_providers WHERE tmdbId = :tmdbId AND mediaType = :mediaType")
    suspend fun get(tmdbId: Int, mediaType: MediaType): WatchProvidersEntity?

    @Query("SELECT * FROM watch_providers")
    fun observeAll(): Flow<List<WatchProvidersEntity>>
}
