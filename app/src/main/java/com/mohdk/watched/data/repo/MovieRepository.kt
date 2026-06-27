package com.mohdk.watched.data.repo

import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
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

    /** Search TMDB. Returns movie facts only; nothing is persisted by searching. */
    suspend fun search(query: String): List<Movie>

    /** TMDB popular movies, used to fill the Search screen before the user types. */
    suspend fun popularMovies(): List<Movie>

    /** Current status of every logged movie by tmdbId, for reflecting state on search results. */
    fun observeLibraryStatuses(): Flow<Map<Int, Status>>

    /**
     * Add or move a movie to [status]. Caches the movie snapshot and upserts a single
     * entry per tmdbId. Marking watched stamps today's date if it was not set; rating and
     * notes are left for the user to fill in later.
     */
    suspend fun addToLibrary(movie: Movie, status: Status)
}
