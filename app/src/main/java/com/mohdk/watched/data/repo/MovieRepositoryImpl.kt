package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.MovieSnapshotDao
import com.mohdk.watched.data.local.UserEntryDao
import com.mohdk.watched.data.local.UserEntryEntity
import com.mohdk.watched.data.remote.TmdbApi
import com.mohdk.watched.data.remote.toMovie
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The real source of truth. Search hits TMDB; the library lives in Room and survives
 * offline. Reads come back as the joined [UserMovie]; writes upsert one entry per movie.
 */
@Singleton
class MovieRepositoryImpl @Inject constructor(
    private val tmdbApi: TmdbApi,
    private val snapshotDao: MovieSnapshotDao,
    private val entryDao: UserEntryDao,
) : MovieRepository {

    override fun observeLibrary(status: Status): Flow<List<UserMovie>> =
        entryDao.observeByStatus(status).map { rows -> rows.map { it.toUserMovie() } }

    override fun observeEntry(entryId: Long): Flow<UserMovie?> =
        entryDao.observeById(entryId).map { it?.toUserMovie() }

    override fun observeLibraryStatuses(): Flow<Map<Int, Status>> =
        entryDao.observeStatuses().map { list -> list.associate { it.tmdbId to it.status } }

    override suspend fun search(query: String): List<Movie> {
        if (query.isBlank()) return emptyList()
        return tmdbApi.searchMovies(query).results.map { it.toMovie() }
    }

    override suspend fun popularMovies(): List<Movie> =
        tmdbApi.popularMovies().results.map { it.toMovie() }

    override suspend fun addToLibrary(movie: Movie, status: Status) {
        snapshotDao.upsert(movie.toSnapshot(cachedAt = System.currentTimeMillis()))
        val today = LocalDate.now()
        val existing = entryDao.getByTmdbId(movie.tmdbId)
        val entry = existing?.copy(
            status = status,
            // Keep an existing watch date; only stamp one when moving to watched without one.
            watchedDate = if (status == Status.WATCHED) existing.watchedDate ?: today
            else existing.watchedDate,
        ) ?: UserEntryEntity(
            tmdbId = movie.tmdbId,
            status = status,
            watchedDate = if (status == Status.WATCHED) today else null,
            userRating = null,
            notes = null,
            addedDate = today,
        )
        entryDao.upsert(entry)
    }
}
