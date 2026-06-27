package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.MovieSnapshotDao
import com.mohdk.watched.data.local.UserEntryDao
import com.mohdk.watched.data.local.UserEntryEntity
import com.mohdk.watched.data.remote.TmdbApi
import com.mohdk.watched.data.remote.toMovie
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The real source of truth. Search and trending hit TMDB (movies and shows together); the
 * library lives in Room and survives offline. Reads come back as the joined [UserMovie];
 * writes upsert one entry per title, keyed by (tmdbId, mediaType).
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

    override fun observeLibraryStatuses(): Flow<Map<MediaKey, Status>> =
        entryDao.observeStatuses().map { list ->
            list.associate { MediaKey(it.tmdbId, it.mediaType) to it.status }
        }

    override suspend fun search(query: String, mediaType: MediaType): List<Movie> {
        if (query.isBlank()) return emptyList()
        val response = when (mediaType) {
            MediaType.MOVIE -> tmdbApi.searchMovies(query)
            MediaType.TV -> tmdbApi.searchTv(query)
        }
        return response.results.map { it.toMovie(mediaType) }
    }

    override suspend fun popular(mediaType: MediaType): List<Movie> {
        val response = when (mediaType) {
            MediaType.MOVIE -> tmdbApi.popularMovies()
            MediaType.TV -> tmdbApi.popularTv()
        }
        return response.results.map { it.toMovie(mediaType) }
    }

    override suspend fun addToLibrary(movie: Movie, status: Status) {
        snapshotDao.upsert(movie.toSnapshot(cachedAt = System.currentTimeMillis()))
        val today = LocalDate.now()
        val existing = entryDao.getByKey(movie.tmdbId, movie.mediaType)
        val entry = existing?.copy(
            status = status,
            // Keep an existing watch date; only stamp one when moving to watched without one.
            watchedDate = if (status == Status.WATCHED) existing.watchedDate ?: today
            else existing.watchedDate,
        ) ?: UserEntryEntity(
            tmdbId = movie.tmdbId,
            mediaType = movie.mediaType,
            status = status,
            watchedDate = if (status == Status.WATCHED) today else null,
            userRating = null,
            notes = null,
            addedDate = today,
        )
        entryDao.upsert(entry)
    }

    override suspend fun updateRating(entryId: Long, rating: Int?) =
        entryDao.updateRating(entryId, rating)

    override suspend fun updateNotes(entryId: Long, notes: String?) =
        entryDao.updateNotes(entryId, notes)
}
