package com.mohdk.watched.data.local

import com.mohdk.watched.domain.model.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory stand-in for [WatchProvidersDao]. */
class FakeWatchProvidersDao : WatchProvidersDao {

    val rows = MutableStateFlow<Map<Pair<Int, MediaType>, WatchProvidersEntity>>(emptyMap())

    override suspend fun upsert(row: WatchProvidersEntity) {
        rows.value = rows.value + ((row.tmdbId to row.mediaType) to row)
    }

    override suspend fun get(tmdbId: Int, mediaType: MediaType): WatchProvidersEntity? =
        rows.value[tmdbId to mediaType]

    override fun observeAll(): Flow<List<WatchProvidersEntity>> = rows.map { it.values.toList() }
}
