package com.mohdk.watched.ui.library

import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.domain.model.WatchAvailability
import com.mohdk.watched.domain.model.WatchProvider
import com.mohdk.watched.domain.providers.dropProviderVariants
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ProviderFilterTest {

    private val netflix = WatchProvider(8, "Netflix", null)
    private val crunchyroll = WatchProvider(283, "Crunchyroll", null)
    private val prime = WatchProvider(119, "Amazon Prime Video", null)

    private fun item(id: Int) = UserMovie(
        entryId = id.toLong(),
        movie = Movie(id, MediaType.MOVIE, "title $id", 2020, null, null, emptyList()),
        status = Status.WATCHLIST,
        watchedDate = null,
        addedDate = LocalDate.of(2026, 1, 1),
    )

    private val items = listOf(item(1), item(2), item(3), item(4))

    private val availability = mapOf(
        item(1).movie.key to WatchAvailability("IN", stream = listOf(netflix, crunchyroll)),
        item(2).movie.key to WatchAvailability("IN", stream = listOf(crunchyroll)),
        // Only rentable on Prime, so Prime does not include it.
        item(3).movie.key to WatchAvailability("IN", rent = listOf(prime), free = listOf(netflix)),
        // Title 4 has not been looked up yet.
    )

    private fun filtered(vararg ids: Int) = filterAndSort(
        source = items,
        filter = LibraryFilter(providers = ids.toSet()),
        query = "",
        sort = SortOrder.TITLE,
        availability = availability,
    ).map { it.movie.tmdbId }

    @Test
    fun `no service picked keeps everything`() {
        assertEquals(listOf(1, 2, 3, 4), filtered())
    }

    @Test
    fun `one service keeps what it includes or offers free`() {
        assertEquals(listOf(1, 3), filtered(netflix.id))
        assertEquals(listOf(1, 2), filtered(crunchyroll.id))
        assertEquals(emptyList<Int>(), filtered(prime.id))
    }

    @Test
    fun `several services match any of them`() {
        assertEquals(listOf(1, 2, 3), filtered(netflix.id, crunchyroll.id))
    }

    @Test
    fun `each picked service counts as an active filter`() {
        assertEquals(2, LibraryFilter(providers = setOf(1, 2)).activeCount)
    }

    @Test
    fun `offered services are the included ones, most titles first then by name`() {
        assertEquals(listOf("Crunchyroll", "Netflix"), providersFor(items, availability).map { it.name })
    }

    @Test
    fun `a variant is dropped only when the plain service is listed too`() {
        val ads = WatchProvider(1796, "Netflix Standard with Ads", null)
        val channel = WatchProvider(1968, "Crunchyroll Amazon Channel", null)

        assertEquals(listOf(netflix, channel), dropProviderVariants(listOf(netflix, ads, channel)))
        assertEquals(listOf(crunchyroll), dropProviderVariants(listOf(crunchyroll, channel)))
        assertEquals(listOf(ads), dropProviderVariants(listOf(ads)))
    }
}
