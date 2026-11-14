package com.mohdk.watched.data.local

import com.mohdk.watched.domain.model.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory stand-in for [MovieSnapshotDao], keyed by (tmdbId, mediaType) like the real table. */
class FakeMovieSnapshotDao : MovieSnapshotDao {

    val snapshots = MutableStateFlow<Map<Pair<Int, MediaType>, MovieSnapshotEntity>>(emptyMap())

    override suspend fun upsert(snapshot: MovieSnapshotEntity) {
        snapshots.value = snapshots.value + ((snapshot.tmdbId to snapshot.mediaType) to snapshot)
    }

    override suspend fun getByKey(tmdbId: Int, mediaType: MediaType): MovieSnapshotEntity? =
        snapshots.value[tmdbId to mediaType]

    // The real query also requires the title to be logged; in these tests every snapshot is.
    override suspend fun getMissingLanguage(): List<MovieSnapshotEntity> =
        snapshots.value.values.filter { it.originalLanguage == null }

    override suspend fun updateLanguage(tmdbId: Int, mediaType: MediaType, language: String) {
        val key = tmdbId to mediaType
        snapshots.value[key]?.let { snapshots.value = snapshots.value + (key to it.copy(originalLanguage = language)) }
    }

    override fun observeByKey(tmdbId: Int, mediaType: MediaType): Flow<MovieSnapshotEntity?> =
        snapshots.map { it[tmdbId to mediaType] }
}
