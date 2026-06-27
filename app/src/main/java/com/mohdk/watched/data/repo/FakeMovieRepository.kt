package com.mohdk.watched.data.repo

import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hardcoded repository used to bring up the architecture skeleton + navigation
 * before any database or network exists (Phase 1). Replaced by the real
 * implementation in Phase 3.
 */
@Singleton
class FakeMovieRepository @Inject constructor() : MovieRepository {

    override fun observeLibrary(status: Status): Flow<List<UserMovie>> =
        flowOf(SAMPLE.filter { it.status == status })

    override fun observeEntry(entryId: Long): Flow<UserMovie?> =
        flowOf(SAMPLE.firstOrNull { it.entryId == entryId })

    override suspend fun search(query: String): List<Movie> {
        delay(300) // pretend to hit the network
        if (query.isBlank()) return emptyList()
        return SAMPLE.map { it.movie }.filter { it.title.contains(query, ignoreCase = true) }
    }

    private companion object {
        val SAMPLE: List<UserMovie> = listOf(
            UserMovie(
                entryId = 1,
                movie = Movie(
                    tmdbId = 27205,
                    title = "Inception",
                    year = 2010,
                    posterPath = "/oYuLEt3zVCKq57qu2F8dT7NIa6f.jpg",
                    synopsis = "A thief who steals corporate secrets through dream-sharing technology.",
                    genres = listOf("Action", "Science Fiction", "Adventure"),
                ),
                status = Status.WATCHED,
                watchedDate = LocalDate.of(2024, 11, 2),
                rating = 9, // 4.5 stars
                notes = "Holds up. The hallway fight still rips.",
                addedDate = LocalDate.of(2024, 11, 2),
            ),
            UserMovie(
                entryId = 2,
                movie = Movie(
                    tmdbId = 157336,
                    title = "Interstellar",
                    year = 2014,
                    posterPath = "/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg",
                    synopsis = "Explorers travel through a wormhole in search of a new home for humanity.",
                    genres = listOf("Adventure", "Drama", "Science Fiction"),
                ),
                status = Status.WATCHED,
                watchedDate = LocalDate.of(2025, 1, 18),
                rating = 8, // 4 stars
                notes = null,
                addedDate = LocalDate.of(2025, 1, 18),
            ),
            UserMovie(
                entryId = 3,
                movie = Movie(
                    tmdbId = 603,
                    title = "The Matrix",
                    year = 1999,
                    posterPath = "/f89U3ADr1oiB1s9GkdPOEpXUk5H.jpg",
                    synopsis = "A hacker learns the true nature of his reality.",
                    genres = listOf("Action", "Science Fiction"),
                ),
                status = Status.WATCHLIST,
                watchedDate = null,
                rating = null,
                notes = null,
                addedDate = LocalDate.of(2025, 2, 9),
            ),
            UserMovie(
                entryId = 4,
                movie = Movie(
                    tmdbId = 550,
                    title = "Fight Club",
                    year = 1999,
                    posterPath = "/pB8BM7pdSp6B6Ih7QZ4DrQ3PmJK.jpg",
                    synopsis = "An insomniac office worker forms an underground fight club.",
                    genres = listOf("Drama"),
                ),
                status = Status.WATCHLIST,
                watchedDate = null,
                rating = null,
                notes = "Recommended by a friend.",
                addedDate = LocalDate.of(2025, 3, 1),
            ),
        )
    }
}
