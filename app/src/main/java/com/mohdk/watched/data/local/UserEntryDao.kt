package com.mohdk.watched.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.mohdk.watched.domain.model.Status
import kotlinx.coroutines.flow.Flow

@Dao
interface UserEntryDao {

    @Upsert
    suspend fun upsert(entry: UserEntryEntity): Long

    @Transaction
    @Query("SELECT * FROM user_entries WHERE status = :status ORDER BY addedDate DESC")
    fun observeByStatus(status: Status): Flow<List<UserEntryWithSnapshot>>

    @Transaction
    @Query("SELECT * FROM user_entries WHERE id = :id")
    fun observeById(id: Long): Flow<UserEntryWithSnapshot?>

    @Query("SELECT tmdbId, status FROM user_entries")
    fun observeStatuses(): Flow<List<EntryStatus>>

    @Query("SELECT * FROM user_entries WHERE tmdbId = :tmdbId")
    suspend fun getByTmdbId(tmdbId: Int): UserEntryEntity?

    @Query("DELETE FROM user_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}
