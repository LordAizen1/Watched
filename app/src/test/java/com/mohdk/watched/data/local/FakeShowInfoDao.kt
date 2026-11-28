package com.mohdk.watched.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory stand-in for [ShowInfoDao]. */
class FakeShowInfoDao : ShowInfoDao {

    val shows = MutableStateFlow<Map<Int, ShowInfoEntity>>(emptyMap())

    override suspend fun upsert(show: ShowInfoEntity) {
        shows.value = shows.value + (show.tmdbId to show)
    }

    override suspend fun get(tmdbId: Int): ShowInfoEntity? = shows.value[tmdbId]

    override fun observeAll(): Flow<List<ShowInfoEntity>> = shows.map { it.values.toList() }
}
