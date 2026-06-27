package com.mohdk.watched.data.repo

import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.TitleDetail
import com.mohdk.watched.domain.model.UserMovie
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

    /**
     * Add or move a movie to [status]. Caches the movie snapshot and upserts a single
     * entry per tmdbId. Marking watched stamps today's date if it was not set; rating and
     * notes are left for the user to fill in later.
     */
    suspend fun addToLibrary(movie: Movie, status: Status)

    /** Set the user's rating (1..10, half-star = 1 unit) for an entry, or null to clear it. */
    suspend fun updateRating(entryId: Long, rating: Int?)

    /** Set the user's free-text notes for an entry, or null when blank. */
    suspend fun updateNotes(entryId: Long, notes: String?)

    /** Move an entry between Watched and Watchlist (keeps rating and notes). */
    suspend fun updateStatus(entryId: Long, status: Status)

    /** Delete an entry from the library. */
    suspend fun removeFromLibrary(entryId: Long)
}
