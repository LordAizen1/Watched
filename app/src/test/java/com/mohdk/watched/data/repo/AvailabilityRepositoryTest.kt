package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.FakeMovieSnapshotDao
import com.mohdk.watched.data.local.FakeShowInfoDao
import com.mohdk.watched.data.local.FakeUserEntryDao
import com.mohdk.watched.data.local.FakeWatchProvidersDao
import com.mohdk.watched.data.remote.FakeTmdbApi
import com.mohdk.watched.data.remote.TmdbProviderDto
import com.mohdk.watched.data.remote.TmdbProvidersResponseDto
import com.mohdk.watched.data.remote.TmdbRegionProvidersDto
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class AvailabilityRepositoryTest {

    private lateinit var dao: FakeWatchProvidersDao
    private lateinit var api: FakeTmdbApi
    private lateinit var repo: MovieRepositoryImpl
    private var region = "IN"

    private val netflix = TmdbProviderDto(id = 8, name = "Netflix", logoPath = "/n.jpg", priority = 0)
    private val netflixAds = TmdbProviderDto(id = 1796, name = "Netflix Standard with Ads", priority = 5)
    private val crunchyroll = TmdbProviderDto(id = 283, name = "Crunchyroll", priority = 2)
    private val store = TmdbProviderDto(id = 3, name = "Google Play Movies", priority = 9)

    private val key = MediaKey(1, MediaType.TV)

    @Before
    fun setUp() {
        val snapshotDao = FakeMovieSnapshotDao()
        dao = FakeWatchProvidersDao()
        api = FakeTmdbApi()
        api.onProviders = {
            TmdbProvidersResponseDto(
                results = mapOf(
                    "IN" to TmdbRegionProvidersDto(
                        link = "https://example.test/watch",
                        flatrate = listOf(crunchyroll, netflixAds, netflix),
                        free = listOf(store.copy(id = 100, name = "Free One")),
                        ads = listOf(store.copy(id = 101, name = "Ad One")),
                        buy = listOf(store),
                    ),
                    "US" to TmdbRegionProvidersDto(flatrate = listOf(crunchyroll)),
                ),
            )
        }
        repo = MovieRepositoryImpl(api, snapshotDao, FakeUserEntryDao(snapshotDao), FakeShowInfoDao(), dao) { region }
    }

    private suspend fun saved() = repo.observeAvailability().first()[key]

    @Test
    fun `keeps this country's services, ordered, with variants removed`() = runTest {
        repo.refreshAvailability(key)

        val here = saved()!!
        assertEquals("IN", here.region)
        assertEquals(listOf("Netflix", "Crunchyroll"), here.stream.map { it.name })
        assertEquals("/n.jpg", here.stream.first().logoPath)
        assertEquals(listOf("Free One", "Ad One"), here.free.map { it.name })
        assertEquals(listOf("Google Play Movies"), here.buy.map { it.name })
        assertEquals("https://example.test/watch", here.link)
        // Paying per title does not count as having it.
        assertFalse(here.included.any { it.name == "Google Play Movies" })
    }

    @Test
    fun `a country with nothing listed is cached as empty`() = runTest {
        region = "BR"

        repo.refreshAvailability(key)
        repo.refreshAvailability(key)

        assertTrue(saved()!!.isEmpty)
        assertEquals(1, api.providerCalls.size)
    }

    @Test
    fun `a fresh answer is reused and a few days old one is fetched again`() = runTest {
        repo.refreshAvailability(key)
        repo.refreshAvailability(key)
        assertEquals(1, api.providerCalls.size)

        val row = dao.get(1, MediaType.TV)!!
        dao.upsert(row.copy(fetchedAt = row.fetchedAt - 4 * 24 * 60 * 60 * 1000L))
        repo.refreshAvailability(key)

        assertEquals(2, api.providerCalls.size)
    }

    @Test
    fun `changing country hides the old answer and fetches again`() = runTest {
        repo.refreshAvailability(key)
        region = "US"

        assertNull(saved())
        repo.refreshAvailability(key)

        assertEquals(listOf("Crunchyroll"), saved()!!.stream.map { it.name })
        assertEquals(2, api.providerCalls.size)
    }

    @Test
    fun `offline reports false and saves nothing`() = runTest {
        api.onProviders = { throw IOException("no network") }

        assertFalse(repo.refreshAvailability(key))
        assertNull(saved())
    }

    @Test
    fun `the library refresh covers every logged title and stops when offline`() = runTest {
        listOf(1, 2, 3).forEach { id ->
            repo.addToLibrary(Movie(id, MediaType.MOVIE, "m$id", 2020, null, null, emptyList()), Status.WATCHLIST)
        }
        repo.refreshLibraryAvailability()
        assertEquals(listOf(1, 2, 3), api.providerCalls)

        dao.rows.value = emptyMap()
        api.providerCalls.clear()
        api.onProviders = { throw IOException("no network") }
        repo.refreshLibraryAvailability()

        assertEquals(1, api.providerCalls.size)
    }
}
