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
import com.mohdk.watched.domain.model.TitleDetail
import com.mohdk.watched.domain.model.UserMovie
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

private const val POPULAR_TTL_MS = 30 * 60 * 1000L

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

    // In-memory cache for the popular list, per media type. This repo is a @Singleton, so it
    // lives for the app process and spares a network call on every Search re-entry / app resume.
    private data class CachedPopular(val movies: List<Movie>, val fetchedAt: Long)
    private val popularCache = mutableMapOf<MediaType, CachedPopular>()
    private val popularMutex = Mutex()

    // Titles the user is browsing from Search but has not logged. In memory only (never written to
    // Room), so the detail screen can show them without polluting the library with orphan rows.
    private val browsedTitles = ConcurrentHashMap<MediaKey, Movie>()

    override fun observeLibrary(status: Status): Flow<List<UserMovie>> =
        entryDao.observeByStatus(status).map { rows -> rows.map { it.toUserMovie() } }

    override fun observeEntry(entryId: Long): Flow<UserMovie?> =
        entryDao.observeById(entryId).map { it?.toUserMovie() }

    override fun observeTitle(key: MediaKey): Flow<TitleDetail?> =
        combine(
            snapshotDao.observeByKey(key.tmdbId, key.mediaType),
            entryDao.observeByKey(key.tmdbId, key.mediaType),
        ) { snapshot, entryView ->
            val entry = entryView?.toUserMovie()
            // Logged entry first (its facts are a snapshot too), then a cached snapshot, then a
            // title the user is only browsing (held in memory, not in the database).
            val movie = entry?.movie ?: snapshot?.toMovie() ?: browsedTitles[key]
            movie?.let { TitleDetail(movie = it, entry = entry) }
        }

    override fun rememberBrowsed(movie: Movie) {
        browsedTitles[movie.key] = movie
    }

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

    override suspend fun popular(mediaType: MediaType): List<Movie> = popularMutex.withLock {
        val cached = popularCache[mediaType]
        val now = System.currentTimeMillis()
        if (cached != null && now - cached.fetchedAt < POPULAR_TTL_MS) {
            return cached.movies
        }
        val response = when (mediaType) {
            MediaType.MOVIE -> tmdbApi.popularMovies()
            MediaType.TV -> tmdbApi.popularTv()
        }
        val movies = response.results.map { it.toMovie(mediaType) }
        popularCache[mediaType] = CachedPopular(movies, now)
        movies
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
            addedDate = today,
        )
        entryDao.upsert(entry)
        // Now that it lives in Room, drop the in-memory browse copy.
        browsedTitles.remove(movie.key)
    }

    override suspend fun updateStatus(entryId: Long, status: Status) {
        val entry = entryDao.getById(entryId) ?: return
        val watchedDate = when (status) {
            // Stamp a watch date when moving to watched (keep an existing one); clear it for watchlist.
            Status.WATCHED -> entry.watchedDate ?: LocalDate.now()
            Status.WATCHLIST -> null
        }
        entryDao.upsert(entry.copy(status = status, watchedDate = watchedDate))
    }

    override suspend fun fillMissingLanguages() {
        for (snapshot in snapshotDao.getMissingLanguage()) {
            val language = try {
                val details = when (snapshot.mediaType) {
                    MediaType.MOVIE -> tmdbApi.movieDetails(snapshot.tmdbId)
                    MediaType.TV -> tmdbApi.tvDetails(snapshot.tmdbId)
                }
                details.originalLanguage.orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                // A title TMDB no longer has will never answer; mark it done. Anything else
                // (rate limit, server error) is skipped and retried on the next launch.
                if (e.code() == 404) "" else continue
            } catch (e: IOException) {
                return // Offline: leave the rest for next time.
            }
            snapshotDao.updateLanguage(snapshot.tmdbId, snapshot.mediaType, language)
        }
    }

    override suspend fun removeFromLibrary(entryId: Long) = entryDao.deleteById(entryId)
}

