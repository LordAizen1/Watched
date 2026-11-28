package com.mohdk.watched.data.local

import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * In-memory stand-in for [UserEntryDao]. The observe* methods join against [snapshotDao] to build
 * [UserMovieView], mirroring the real DAO's INNER JOIN on (tmdbId, mediaType).
 */
class FakeUserEntryDao(private val snapshotDao: FakeMovieSnapshotDao) : UserEntryDao {

    private val entries = MutableStateFlow<List<UserEntryEntity>>(emptyList())
    private var nextId = 1L

    override suspend fun upsert(entry: UserEntryEntity): Long {
        val list = entries.value
        return if (entry.id != 0L && list.any { it.id == entry.id }) {
            entries.value = list.map { if (it.id == entry.id) entry else it }
            entry.id
        } else {
            val id = if (entry.id != 0L) entry.id else nextId++
            entries.value = list + entry.copy(id = id)
            id
        }
    }

    override fun observeByStatus(status: Status): Flow<List<UserMovieView>> =
        combine(entries, snapshotDao.snapshots) { es, snaps ->
            es.filter { it.status == status }
                .mapNotNull { e -> snaps[e.tmdbId to e.mediaType]?.let { view(e, it) } }
                .sortedByDescending { it.addedDate }
        }

    override fun observeById(id: Long): Flow<UserMovieView?> =
        combine(entries, snapshotDao.snapshots) { es, snaps ->
            es.firstOrNull { it.id == id }?.let { e -> snaps[e.tmdbId to e.mediaType]?.let { view(e, it) } }
        }

    override fun observeByKey(tmdbId: Int, mediaType: MediaType): Flow<UserMovieView?> =
        combine(entries, snapshotDao.snapshots) { es, snaps ->
            es.firstOrNull { it.tmdbId == tmdbId && it.mediaType == mediaType }
                ?.let { e -> snaps[tmdbId to mediaType]?.let { view(e, it) } }
        }

    override fun observeStatuses(): Flow<List<EntryStatus>> =
        entries.map { list -> list.map { EntryStatus(it.tmdbId, it.mediaType, it.status) } }

    override suspend fun getByKey(tmdbId: Int, mediaType: MediaType): UserEntryEntity? =
        entries.value.firstOrNull { it.tmdbId == tmdbId && it.mediaType == mediaType }

    override suspend fun getById(id: Long): UserEntryEntity? =
        entries.value.firstOrNull { it.id == id }

    override suspend fun getWatchingShowIds(): List<Int> =
        entries.value.filter { it.status == Status.WATCHING && it.mediaType == MediaType.TV }.map { it.tmdbId }

    override suspend fun getAll(): List<UserEntryEntity> = entries.value.sortedBy { it.id }

    override suspend fun deleteById(id: Long) {
        entries.value = entries.value.filterNot { it.id == id }
    }

    private fun view(e: UserEntryEntity, s: MovieSnapshotEntity) = UserMovieView(
        entryId = e.id,
        status = e.status,
        watchedDate = e.watchedDate,
        addedDate = e.addedDate,
        tmdbId = s.tmdbId,
        mediaType = s.mediaType,
        title = s.title,
        year = s.year,
        posterPath = s.posterPath,
        synopsis = s.synopsis,
        genres = s.genres,
        originalLanguage = s.originalLanguage,
        progressSeason = e.progressSeason,
        progressEpisode = e.progressEpisode,
    )
}
