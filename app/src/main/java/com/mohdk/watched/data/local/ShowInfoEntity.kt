package com.mohdk.watched.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Cached episode facts for one series, so progress tracking works offline. Only shows need it,
 * so the TV id alone is the key. [seasons] is encoded by the mappers, and [fetchedAt] decides
 * when the row is stale enough to ask TMDB again.
 */
@Entity(tableName = "show_info")
data class ShowInfoEntity(
    @PrimaryKey val tmdbId: Int,
    val seasons: String,
    val lastSeason: Int?,
    val lastEpisode: Int?,
    val nextSeason: Int?,
    val nextEpisode: Int?,
    val nextAirDate: LocalDate?,
    val ended: Boolean,
    val fetchedAt: Long,
)

@Dao
interface ShowInfoDao {

    @Upsert
    suspend fun upsert(show: ShowInfoEntity)

    @Query("SELECT * FROM show_info WHERE tmdbId = :tmdbId")
    suspend fun get(tmdbId: Int): ShowInfoEntity?

    @Query("SELECT * FROM show_info")
    fun observeAll(): Flow<List<ShowInfoEntity>>
}
