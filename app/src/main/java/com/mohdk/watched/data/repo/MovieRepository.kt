package com.mohdk.watched.data.repo

import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.ShowInfo
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.TitleDetail
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.domain.model.WatchAvailability
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for movie data. Decides what comes from Room (the user's
 * own logged data — always offline-capable) vs. the network (TMDB search). Nothing
 * above this layer knows where the data originated.
 *
 * Phase 1 is backed by [FakeMovieRepository]; the Room/Retrofit-backed implementation
 * arrives in Phases 2–3.
 */
interface MovieRepository {

    /** The user's logged movies for a given list, newest first. */
    fun observeLibrary(status: Status): Flow<List<UserMovie>>

    /** A single logged entry by its local id, or null if it no longer exists. */
    fun observeEntry(entryId: Long): Flow<UserMovie?>

    /**
     * One title's facts joined with the user's entry (null when not logged), keyed by title.
     * Backs the shared detail screen for both library items and browsed search results. Emits
     * null only while neither a logged entry, a cached snapshot, nor a browsed title exists.
     */
    fun observeTitle(key: MediaKey): Flow<TitleDetail?>

    /**
     * Hold a browsed title's facts in memory so the detail screen can show it. Nothing is written
     * to the database: a browsed title is forgotten on process death unless the user logs it.
     */
    fun rememberBrowsed(movie: Movie)

    /** Search TMDB for movies or shows. Returns facts only; nothing is persisted by searching. */
    suspend fun search(query: String, mediaType: MediaType): List<Movie>

    /** TMDB popular movies or shows, used to fill the Search screen before the user types. */
    suspend fun popular(mediaType: MediaType): List<Movie>

    /** Current status of every logged title by key, for reflecting state on search results. */
    fun observeLibraryStatuses(): Flow<Map<MediaKey, Status>>

    /** Cached episode facts for every series we have them for, keyed by TV id. */
    fun observeShows(): Flow<Map<Int, ShowInfo>>

    /**
     * Fetch episode facts for one series if there are none or they are more than a day old.
     * Stops quietly when offline, keeping whatever is cached.
     */
    suspend fun refreshShow(tmdbId: Int)

    /** [refreshShow] for every series in the Watching list. */
    suspend fun refreshWatchingShows()

    /** Save where the user is in a series. */
    suspend fun setProgress(entryId: Long, progress: Progress)

    /**
     * Add or move a movie to [status]. Caches the movie snapshot and upserts a single
     * entry per tmdbId. Marking watched stamps today's date if it was not set.
     */
    suspend fun addToLibrary(movie: Movie, status: Status)

    /** Move an entry between the Watching, Watchlist and Watched lists . */
    suspend fun updateStatus(entryId: Long, status: Status)

    /**
     * Look up and save the original language of any logged title that has none yet. Safe to call
     * on every launch: it only touches titles still missing one, and stops quietly when offline.
     */
    suspend fun fillMissingLanguages()

    /** Cached "where to watch" for every title we have it for, in the device's country. */
    fun observeAvailability(): Flow<Map<MediaKey, WatchAvailability>>

    /**
     * Fetch where one title can be watched if that is missing, a few days old, or for another
     * country. Returns false when there is no network.
     */
    suspend fun refreshAvailability(key: MediaKey): Boolean

    /** [refreshAvailability] for every logged title, stopping at the first sign of being offline. */
    suspend fun refreshLibraryAvailability()

    /** Delete an entry from the library. */
    suspend fun removeFromLibrary(entryId: Long)
}
