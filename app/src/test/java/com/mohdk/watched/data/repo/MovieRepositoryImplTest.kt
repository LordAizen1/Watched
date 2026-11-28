package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.FakeMovieSnapshotDao
import com.mohdk.watched.data.local.FakeShowInfoDao
import com.mohdk.watched.data.local.FakeUserEntryDao
import com.mohdk.watched.data.local.FakeWatchProvidersDao
import com.mohdk.watched.data.local.UserEntryEntity
import com.mohdk.watched.data.remote.FakeTmdbApi
import com.mohdk.watched.data.remote.TmdbDetailDto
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
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate

class MovieRepositoryImplTest {

    private lateinit var snapshotDao: FakeMovieSnapshotDao
    private lateinit var entryDao: FakeUserEntryDao
    private lateinit var showDao: FakeShowInfoDao
    private lateinit var api: FakeTmdbApi
    private lateinit var repo: MovieRepositoryImpl

    @Before
    fun setUp() {
        snapshotDao = FakeMovieSnapshotDao()
        entryDao = FakeUserEntryDao(snapshotDao)
        api = FakeTmdbApi()
        showDao = FakeShowInfoDao()
        repo = MovieRepositoryImpl(api, snapshotDao, entryDao, showDao, FakeWatchProvidersDao()) { "IN" }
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
    fun `re-adding a title keeps one entry and moves it to the new list`() = runTest {
        repo.addToLibrary(movie(), Status.WATCHLIST)

        repo.addToLibrary(movie(), Status.WATCHED)

        assertEquals(1, entryDao.observeStatuses().first().size)
        val entry = entryDao.getByKey(1, MediaType.MOVIE)!!
        assertEquals(Status.WATCHED, entry.status)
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

    // Language fill-in for titles saved before language was tracked

    private fun savedLanguage(id: Int) = snapshotDao.snapshots.value[id to MediaType.MOVIE]!!.originalLanguage

    @Test
    fun `filling languages saves each titles original language`() = runTest {
        repo.addToLibrary(movie(1), Status.WATCHED)
        repo.addToLibrary(movie(2), Status.WATCHLIST)
        api.onDetails = { id -> TmdbDetailDto(id, if (id == 1) "hi" else "ko") }

        repo.fillMissingLanguages()

        assertEquals("hi", savedLanguage(1))
        assertEquals("ko", savedLanguage(2))
    }

    @Test
    fun `titles that already have a language are not looked up again`() = runTest {
        repo.addToLibrary(movie(1).copy(language = "ja"), Status.WATCHED)
        repo.addToLibrary(movie(2), Status.WATCHED)

        repo.fillMissingLanguages()

        assertEquals(listOf(2), api.detailCalls)
        assertEquals("ja", savedLanguage(1))
    }

    @Test
    fun `offline stops quietly and leaves the rest for next time`() = runTest {
        repo.addToLibrary(movie(1), Status.WATCHED)
        repo.addToLibrary(movie(2), Status.WATCHED)
        api.onDetails = { throw IOException("no network") }

        repo.fillMissingLanguages()

        assertEquals(1, api.detailCalls.size)
        assertNull(savedLanguage(1))
        assertNull(savedLanguage(2))
    }

    @Test
    fun `a title TMDB no longer has is marked done so it is not retried`() = runTest {
        repo.addToLibrary(movie(1), Status.WATCHED)
        api.onDetails = { throw HttpException(Response.error<Any>(404, "".toResponseBody())) }

        repo.fillMissingLanguages()

        assertEquals("", savedLanguage(1))
    }

    @Test
    fun `a server error skips that title and carries on with the others`() = runTest {
        repo.addToLibrary(movie(1), Status.WATCHED)
        repo.addToLibrary(movie(2), Status.WATCHED)
        api.onDetails = { id ->
            if (id == 1) throw HttpException(Response.error<Any>(500, "".toResponseBody()))
            TmdbDetailDto(id, "fr")
        }

        repo.fillMissingLanguages()

        assertNull(savedLanguage(1))
        assertEquals("fr", savedLanguage(2))
    }
}
