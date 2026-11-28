package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.MovieSnapshotDao
import com.mohdk.watched.data.local.ShowInfoDao
import com.mohdk.watched.data.local.UserEntryDao
import com.mohdk.watched.data.local.UserEntryEntity
import com.mohdk.watched.data.local.WatchProvidersDao
import com.mohdk.watched.data.region.RegionProvider
import com.mohdk.watched.data.remote.TmdbApi
import com.mohdk.watched.data.remote.TmdbRegionProvidersDto
import com.mohdk.watched.data.remote.toMovie
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.ShowInfo
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.TitleDetail
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.domain.model.WatchAvailability
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
private const val SHOW_TTL_MS = 24 * 60 * 60 * 1000L
private const val PROVIDERS_TTL_MS = 3 * 24 * 60 * 60 * 1000L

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
    private val showDao: ShowInfoDao,
    private val providersDao: WatchProvidersDao,
    private val regionProvider: RegionProvider,
) : MovieRepository {

    // Held per title, so opening a detail screen never waits for the whole library to finish.
    private val providersMutex = Mutex()

    // One refresh at a time, so two screens asking together do not fetch the same show twice.
    private val showMutex = Mutex()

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
        val entry = existing?.movedTo(status, today) ?: UserEntryEntity(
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
        entryDao.upsert(entry.movedTo(status, LocalDate.now()))
    }

    /**
     * The rules for changing lists, shared by adding and moving:
     * only Watched carries a watch date (an existing one is kept, otherwise today), and starting
     * a finished title again is a rewatch, so its episode progress starts over.
     */
    private fun UserEntryEntity.movedTo(target: Status, today: LocalDate): UserEntryEntity {
        val rewatch = status == Status.WATCHED && target == Status.WATCHING
        return copy(
            status = target,
            watchedDate = if (target == Status.WATCHED) watchedDate ?: today else null,
            progressSeason = if (rewatch) null else progressSeason,
            progressEpisode = if (rewatch) null else progressEpisode,
        )
    }

    override fun observeShows(): Flow<Map<Int, ShowInfo>> =
        showDao.observeAll().map { rows -> rows.associate { it.tmdbId to it.toShowInfo() } }

    override suspend fun refreshShow(tmdbId: Int) {
        showMutex.withLock { fetchShowIfStale(tmdbId) }
    }

    override suspend fun refreshWatchingShows() {
        showMutex.withLock {
            for (tmdbId in entryDao.getWatchingShowIds()) {
                if (!fetchShowIfStale(tmdbId)) break
            }
        }
    }

    /** Returns false when there is no network, so a caller with more shows can stop trying. */
    private suspend fun fetchShowIfStale(tmdbId: Int): Boolean {
        val now = System.currentTimeMillis()
        val cached = showDao.get(tmdbId)
        if (cached != null && now - cached.fetchedAt < SHOW_TTL_MS) return true
        try {
            showDao.upsert(tmdbApi.tvDetails(tmdbId).toShowInfoEntity(tmdbId, now))
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            // Keep the cached copy; the next refresh tries again.
        } catch (e: IOException) {
            return false
        }
        return true
    }

    override suspend fun setProgress(entryId: Long, progress: Progress) {
        val entry = entryDao.getById(entryId) ?: return
        entryDao.upsert(entry.copy(progressSeason = progress.season, progressEpisode = progress.episode))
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

    override fun observeAvailability(): Flow<Map<MediaKey, WatchAvailability>> =
        providersDao.observeAll().map { rows ->
            val region = regionProvider.region()
            rows.filter { it.region == region }
                .associate { MediaKey(it.tmdbId, it.mediaType) to it.toAvailability() }
        }

    override suspend fun refreshAvailability(key: MediaKey): Boolean = providersMutex.withLock {
        val region = regionProvider.region()
        val now = System.currentTimeMillis()
        val cached = providersDao.get(key.tmdbId, key.mediaType)
        if (cached != null && cached.region == region && now - cached.fetchedAt < PROVIDERS_TTL_MS) {
            return@withLock true
        }
        try {
            val response = when (key.mediaType) {
                MediaType.MOVIE -> tmdbApi.movieProviders(key.tmdbId)
                MediaType.TV -> tmdbApi.tvProviders(key.tmdbId)
            }
            // A country with no entry means nothing is listed there, which is worth caching too.
            val here = response.results[region] ?: TmdbRegionProvidersDto()
            providersDao.upsert(here.toEntity(key, region, now))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            true // Keep the cached copy; the next refresh tries again.
        } catch (e: IOException) {
            false
        }
    }

    override suspend fun refreshLibraryAvailability() {
        for (entry in entryDao.observeStatuses().first()) {
            if (!refreshAvailability(MediaKey(entry.tmdbId, entry.mediaType))) return
        }
    }

    override suspend fun removeFromLibrary(entryId: Long) = entryDao.deleteById(entryId)
}

