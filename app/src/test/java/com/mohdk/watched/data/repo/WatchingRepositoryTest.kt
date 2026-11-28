package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.FakeMovieSnapshotDao
import com.mohdk.watched.data.local.FakeShowInfoDao
import com.mohdk.watched.data.local.FakeUserEntryDao
import com.mohdk.watched.data.local.FakeWatchProvidersDao
import com.mohdk.watched.data.remote.FakeTmdbApi
import com.mohdk.watched.data.remote.TmdbDetailDto
import com.mohdk.watched.data.remote.TmdbEpisodeDto
import com.mohdk.watched.data.remote.TmdbSeasonDto
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.Status
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

/** The Watching list: moving titles in and out of it, episode progress, and the show cache. */
class WatchingRepositoryTest {

    private lateinit var entryDao: FakeUserEntryDao
    private lateinit var showDao: FakeShowInfoDao
    private lateinit var api: FakeTmdbApi
    private lateinit var repo: MovieRepositoryImpl

    @Before
    fun setUp() {
        val snapshotDao = FakeMovieSnapshotDao()
        entryDao = FakeUserEntryDao(snapshotDao)
        showDao = FakeShowInfoDao()
        api = FakeTmdbApi()
        api.onDetails = { id -> twoSeasonShow(id) }
        repo = MovieRepositoryImpl(api, snapshotDao, entryDao, showDao, FakeWatchProvidersDao()) { "IN" }
    }

    private fun show(id: Int = 1) =
        Movie(id, MediaType.TV, "show $id", 2020, null, null, listOf("Drama"), language = "en")

    private fun twoSeasonShow(id: Int) = TmdbDetailDto(
        id = id,
        status = "Returning Series",
        seasons = listOf(
            TmdbSeasonDto(seasonNumber = 1, episodeCount = 2, airDate = "2020-01-01"),
            TmdbSeasonDto(seasonNumber = 2, episodeCount = 2, airDate = "2021-01-01"),
        ),
        lastEpisodeToAir = TmdbEpisodeDto(seasonNumber = 2, episodeNumber = 2),
        nextEpisodeToAir = TmdbEpisodeDto(seasonNumber = 3, episodeNumber = 1, airDate = ""),
    )

    private suspend fun entry(id: Int = 1) = entryDao.getByKey(id, MediaType.TV)!!

    private suspend fun progress(id: Int = 1) = progressOf(entry(id).progressSeason, entry(id).progressEpisode)

    @Test
    fun `adding as watching has no watch date and no progress yet`() = runTest {
        repo.addToLibrary(show(), Status.WATCHING)

        assertEquals(Status.WATCHING, entry().status)
        assertNull(entry().watchedDate)
        assertNull(progress())
    }

    @Test
    fun `finishing a show stamps today`() = runTest {
        repo.addToLibrary(show(), Status.WATCHING)

        repo.updateStatus(entry().id, Status.WATCHED)

        assertEquals(LocalDate.now(), entry().watchedDate)
    }

    @Test
    fun `rewatching clears the old date and starts progress over`() = runTest {
        repo.addToLibrary(show(), Status.WATCHED)
        repo.setProgress(entry().id, Progress(2, 2))

        repo.updateStatus(entry().id, Status.WATCHING)

        assertNull(entry().watchedDate)
        assertNull(progress())
    }

    @Test
    fun `adding a watched show as watching from search is a rewatch too`() = runTest {
        repo.addToLibrary(show(), Status.WATCHED)
        repo.setProgress(entry().id, Progress(2, 2))

        repo.addToLibrary(show(), Status.WATCHING)

        assertNull(entry().watchedDate)
        assertNull(progress())
    }

    @Test
    fun `pausing to the watchlist and coming back keeps the position`() = runTest {
        repo.addToLibrary(show(), Status.WATCHING)
        repo.setProgress(entry().id, Progress(1, 2))

        repo.updateStatus(entry().id, Status.WATCHLIST)
        repo.updateStatus(entry().id, Status.WATCHING)

        assertEquals(Progress(1, 2), progress())
    }

    @Test
    fun `saved progress can be read back and does not move the show off the list`() = runTest {
        repo.addToLibrary(show(), Status.WATCHING)

        repo.setProgress(entry().id, Progress(2, 2))

        assertEquals(Progress(2, 2), repo.observeLibrary(Status.WATCHING).first().single().progress)
        assertEquals(Status.WATCHING, entry().status)
    }

    @Test
    fun `refresh caches the show and can be read back`() = runTest {
        repo.refreshShow(1)

        val info = repo.observeShows().first().getValue(1)
        assertEquals(listOf(1 to 2, 2 to 2), info.seasons.map { it.number to it.episodeCount })
        assertEquals(LocalDate.of(2020, 1, 1), info.seasons.first().airDate)
        assertEquals(2, info.lastAired?.episode)
        // TMDB sends an empty string for an unknown date.
        assertNull(info.nextToAir?.airDate)
        assertEquals(false, info.ended)
    }

    @Test
    fun `ended and cancelled shows are marked as ended`() = runTest {
        api.onDetails = { id -> twoSeasonShow(id).copy(status = if (id == 1) "Ended" else "Canceled") }

        repo.refreshShow(1)
        repo.refreshShow(2)

        assertTrue(repo.observeShows().first().values.all { it.ended })
    }

    @Test
    fun `a fresh cache is not fetched again but a day old one is`() = runTest {
        repo.refreshShow(1)
        repo.refreshShow(1)
        assertEquals(1, api.detailCalls.size)

        val cached = showDao.get(1)!!
        showDao.upsert(cached.copy(fetchedAt = cached.fetchedAt - 25 * 60 * 60 * 1000L))
        repo.refreshShow(1)

        assertEquals(2, api.detailCalls.size)
    }

    @Test
    fun `only series on the watching list are refreshed`() = runTest {
        repo.addToLibrary(show(1), Status.WATCHING)
        repo.addToLibrary(show(2), Status.WATCHLIST)
        repo.addToLibrary(show(3).copy(mediaType = MediaType.MOVIE), Status.WATCHING)

        repo.refreshWatchingShows()

        assertEquals(listOf(1), api.detailCalls)
    }

    @Test
    fun `offline keeps the cached copy and stops asking`() = runTest {
        repo.addToLibrary(show(1), Status.WATCHING)
        repo.addToLibrary(show(2), Status.WATCHING)
        repo.refreshShow(1)
        val cached = showDao.get(1)!!.copy(fetchedAt = 0L)
        showDao.upsert(cached)
        api.detailCalls.clear()
        api.onDetails = { throw IOException("no network") }

        repo.refreshWatchingShows()

        assertEquals(1, api.detailCalls.size)
        assertEquals(cached, showDao.get(1))
    }
}
