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

    override fun observeByKey(tmdbId: Int, mediaType: MediaType): Flow<MovieSnapshotEntity?> =
        snapshots.map { it[tmdbId to mediaType] }
}
