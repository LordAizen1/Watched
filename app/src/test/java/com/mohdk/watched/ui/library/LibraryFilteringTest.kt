package com.mohdk.watched.ui.library

import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LibraryFilteringTest {

    private fun item(
        id: Long,
        title: String,
        genres: List<String> = emptyList(),
        type: MediaType = MediaType.MOVIE,
        year: Int? = 2020,
        language: String? = null,
        watchedDate: LocalDate? = null,
        addedDate: LocalDate = LocalDate.of(2026, 1, 1),
    ) = UserMovie(
        entryId = id,
        movie = Movie(id.toInt(), type, title, year, null, null, genres, language),
        status = Status.WATCHED,
        watchedDate = watchedDate,
        addedDate = addedDate,
    )

    private val items = listOf(
        item(1, "Alpha", genres = listOf("Drama"), type = MediaType.TV, year = 1994, language = "hi",
            watchedDate = LocalDate.of(2026, 3, 1), addedDate = LocalDate.of(2026, 1, 1)),
        item(2, "bravo", genres = listOf("Action", "Drama"), year = 2021, language = "en",
            watchedDate = null, addedDate = LocalDate.of(2026, 2, 1)),
        item(3, "Charlie", genres = listOf("Action"), year = null, language = null,
            watchedDate = LocalDate.of(2026, 1, 15), addedDate = LocalDate.of(2026, 3, 1)),
    )

    private fun run(
        filter: LibraryFilter = LibraryFilter(),
        query: String = "",
        sort: SortOrder = SortOrder.TITLE,
        ascending: Boolean = sort.defaultAscending,
    ) = filterAndSort(items, filter, query, sort, ascending).map { it.entryId }

    // Filters

    @Test
    fun `genre filter keeps only matching titles`() {
        assertEquals(listOf(2L, 3L), run(LibraryFilter(genres = setOf("Action"))))
    }

    @Test
    fun `several genres must all match`() {
        assertEquals(listOf(2L), run(LibraryFilter(genres = setOf("Action", "Drama"))))
    }

    @Test
    fun `type filter separates movies from series`() {
        assertEquals(listOf(1L), run(LibraryFilter(type = MediaType.TV)))
        assertEquals(listOf(2L, 3L), run(LibraryFilter(type = MediaType.MOVIE)))
    }

    @Test
    fun `decade filter matches the release decade and skips titles with no year`() {
        assertEquals(listOf(1L), run(LibraryFilter(decade = 1990)))
        assertEquals(listOf(2L), run(LibraryFilter(decade = 2020)))
    }

    @Test
    fun `language filter keeps only that language and skips titles with none saved`() {
        assertEquals(listOf(1L), run(LibraryFilter(language = "hi")))
        assertEquals(listOf(2L), run(LibraryFilter(language = "en")))
        assertEquals(emptyList<Long>(), run(LibraryFilter(language = "ko")))
    }

    @Test
    fun `filters combine`() {
        assertEquals(emptyList<Long>(), run(LibraryFilter(type = MediaType.TV, genres = setOf("Action"))))
    }

    @Test
    fun `query matches title case-insensitively and is trimmed`() {
        assertEquals(listOf(2L), run(query = "  bra "))
    }

    @Test
    fun `no filter and blank query keep everything`() {
        assertEquals(3, run(sort = SortOrder.DATE_ADDED).size)
    }

    @Test
    fun `active filter count adds type, each genre, decade and language`() {
        val filter = LibraryFilter(type = MediaType.MOVIE, genres = setOf("Action", "Drama"), decade = 2020, language = "hi")
        assertEquals(5, filter.activeCount)
        assertEquals(0, LibraryFilter().activeCount)
    }

    // Sorting

    @Test
    fun `date added sorts newest first by default`() {
        assertEquals(listOf(3L, 2L, 1L), run(sort = SortOrder.DATE_ADDED))
    }

    @Test
    fun `date added can be flipped to oldest first`() {
        assertEquals(listOf(1L, 2L, 3L), run(sort = SortOrder.DATE_ADDED, ascending = true))
    }

    @Test
    fun `watch date sorts recent first with undated last`() {
        assertEquals(listOf(1L, 3L, 2L), run(sort = SortOrder.WATCH_DATE))
    }

    @Test
    fun `undated titles stay last when the watch date sort is flipped`() {
        assertEquals(listOf(3L, 1L, 2L), run(sort = SortOrder.WATCH_DATE, ascending = true))
    }

    @Test
    fun `title sorts A to Z case-insensitively and can be flipped`() {
        assertEquals(listOf(1L, 2L, 3L), run(sort = SortOrder.TITLE))
        assertEquals(listOf(3L, 2L, 1L), run(sort = SortOrder.TITLE, ascending = false))
    }

    @Test
    fun `release year sorts newest first with no-year titles last`() {
        assertEquals(listOf(2L, 1L, 3L), run(sort = SortOrder.YEAR))
        assertEquals(listOf(1L, 2L, 3L), run(sort = SortOrder.YEAR, ascending = true))
    }

    // Recently watched carousel

    @Test
    fun `recently watched is newest first, dated only, and capped`() {
        assertEquals(listOf(1L, 3L), recentlyWatched(items, limit = 5).map { it.entryId })
        assertEquals(listOf(1L), recentlyWatched(items, limit = 1).map { it.entryId })
    }

    @Test
    fun `recently watched breaks same-day ties by the later entry`() {
        val day = LocalDate.of(2026, 5, 5)
        val tied = listOf(
            item(10, "First", watchedDate = day, addedDate = day),
            item(11, "Second", watchedDate = day, addedDate = day),
        )
        assertEquals(listOf(11L, 10L), recentlyWatched(tied, limit = 5).map { it.entryId })
    }

    @Test
    fun `decade of a year rounds down`() {
        assertEquals(1990, decadeOf(1999))
        assertEquals(2020, decadeOf(2020))
    }
}
