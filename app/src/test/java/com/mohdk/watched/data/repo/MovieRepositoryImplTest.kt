package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.FakeMovieSnapshotDao
import com.mohdk.watched.data.local.FakeUserEntryDao
import com.mohdk.watched.data.local.UserEntryEntity
import com.mohdk.watched.data.remote.FakeTmdbApi
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class MovieRepositoryImplTest {

    private lateinit var snapshotDao: FakeMovieSnapshotDao
    private lateinit var entryDao: FakeUserEntryDao
    private lateinit var repo: MovieRepositoryImpl

    @Before
    fun setUp() {
        snapshotDao = FakeMovieSnapshotDao()
        entryDao = FakeUserEntryDao(snapshotDao)
        repo = MovieRepositoryImpl(FakeTmdbApi(), snapshotDao, entryDao)
    }

    private fun movie(id: Int = 1, type: MediaType = MediaType.MOVIE) = Movie(
        tmdbId = id,
        mediaType = type,
        title = "title $id",
        year = 2020,
        posterPath = null,
        synopsis = null,
        genres = listOf("Drama"),
    )

    @Test
    fun `adding as watched stamps today`() = runTest {
        repo.addToLibrary(movie(), Status.WATCHED)
        val entry = entryDao.getByKey(1, MediaType.MOVIE)!!
        assertEquals(Status.WATCHED, entry.status)
        assertEquals(LocalDate.now(), entry.watchedDate)
    }

    @Test
    fun `adding to the watchlist leaves no watch date`() = runTest {
        repo.addToLibrary(movie(), Status.WATCHLIST)
        val entry = entryDao.getByKey(1, MediaType.MOVIE)!!
        assertEquals(Status.WATCHLIST, entry.status)
        assertNull(entry.watchedDate)
    }

    @Test
    fun `re-adding a title keeps one entry and preserves rating and notes`() = runTest {
        repo.addToLibrary(movie(), Status.WATCHLIST)
        val id = entryDao.getByKey(1, MediaType.MOVIE)!!.id
        repo.updateRating(id, 8)
        repo.updateNotes(id, "great")

        repo.addToLibrary(movie(), Status.WATCHED)

        assertEquals(1, entryDao.observeStatuses().first().size)
        val entry = entryDao.getByKey(1, MediaType.MOVIE)!!
        assertEquals(Status.WATCHED, entry.status)
        assertEquals(8, entry.userRating)
        assertEquals("great", entry.notes)
        assertEquals(LocalDate.now(), entry.watchedDate)
    }

    @Test
    fun `moving to watchlist clears the date and back to watched restamps it`() = runTest {
        repo.addToLibrary(movie(), Status.WATCHED)
        val id = entryDao.getByKey(1, MediaType.MOVIE)!!.id

        repo.updateStatus(id, Status.WATCHLIST)
        assertNull(entryDao.getById(id)!!.watchedDate)

        repo.updateStatus(id, Status.WATCHED)
        assertEquals(LocalDate.now(), entryDao.getById(id)!!.watchedDate)
    }

    @Test
    fun `moving to watched keeps an existing earlier date`() = runTest {
        snapshotDao.upsert(movie().toSnapshot(cachedAt = 0L))
        val old = LocalDate.of(2020, 1, 1)
        val id = entryDao.upsert(
            UserEntryEntity(
                tmdbId = 1,
                mediaType = MediaType.MOVIE,
                status = Status.WATCHED,
                watchedDate = old,
                userRating = null,
                notes = null,
                addedDate = old,
            ),
        )

        repo.updateStatus(id, Status.WATCHED)

        assertEquals(old, entryDao.getById(id)!!.watchedDate)
    }

    @Test
    fun `removing deletes the entry`() = runTest {
        repo.addToLibrary(movie(), Status.WATCHED)
        val id = entryDao.getByKey(1, MediaType.MOVIE)!!.id
        repo.removeFromLibrary(id)
        assertNull(entryDao.getById(id))
    }

    @Test
    fun `observeTitle is null for an unknown title`() = runTest {
        assertNull(repo.observeTitle(MediaKey(1, MediaType.MOVIE)).first())
    }

    @Test
    fun `observeTitle shows a browsed title, then the logged entry once added`() = runTest {
        val key = MediaKey(1, MediaType.MOVIE)
        repo.rememberBrowsed(movie())

        val browsed = repo.observeTitle(key).first()
        assertNotNull(browsed)
        assertNull(browsed!!.entry)
        assertEquals("title 1", browsed.movie.title)

        repo.addToLibrary(movie(), Status.WATCHLIST)

        val logged = repo.observeTitle(key).first()
        assertNotNull(logged!!.entry)
        assertEquals(Status.WATCHLIST, logged.entry!!.status)
    }
}
