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
        rating: Int? = null,
        watchedDate: LocalDate? = null,
        addedDate: LocalDate = LocalDate.of(2026, 1, 1),
    ) = UserMovie(
        entryId = id,
        movie = Movie(id.toInt(), MediaType.MOVIE, title, 2020, null, null, genres),
        status = Status.WATCHED,
        watchedDate = watchedDate,
        rating = rating,
        notes = null,
        addedDate = addedDate,
    )

    private val items = listOf(
        item(1, "Alpha", genres = listOf("Drama"), rating = 6,
            watchedDate = LocalDate.of(2026, 3, 1), addedDate = LocalDate.of(2026, 1, 1)),
        item(2, "bravo", genres = listOf("Action", "Drama"), rating = 10,
            watchedDate = null, addedDate = LocalDate.of(2026, 2, 1)),
        item(3, "Charlie", genres = listOf("Action"), rating = null,
            watchedDate = LocalDate.of(2026, 1, 15), addedDate = LocalDate.of(2026, 3, 1)),
    )

    @Test
    fun `genre filter keeps only matching titles`() {
        val result = filterAndSort(items, genre = "Action", query = "", sort = SortOrder.TITLE)
        assertEquals(listOf(2L, 3L), result.map { it.entryId })
    }

    @Test
    fun `query matches title case-insensitively and is trimmed`() {
        val result = filterAndSort(items, genre = null, query = "  bra ", sort = SortOrder.TITLE)
        assertEquals(listOf(2L), result.map { it.entryId })
    }

    @Test
    fun `null genre and blank query keep everything`() {
        val result = filterAndSort(items, genre = null, query = "", sort = SortOrder.DATE_ADDED)
        assertEquals(3, result.size)
    }

    @Test
    fun `date added sorts newest first`() {
        val result = filterAndSort(items, null, "", SortOrder.DATE_ADDED)
        assertEquals(listOf(3L, 2L, 1L), result.map { it.entryId })
    }

    @Test
    fun `rating sorts high to low with unrated last`() {
        val result = filterAndSort(items, null, "", SortOrder.RATING)
        assertEquals(listOf(2L, 1L, 3L), result.map { it.entryId })
    }

    @Test
    fun `watch date sorts recent first with undated last`() {
        val result = filterAndSort(items, null, "", SortOrder.WATCH_DATE)
        assertEquals(listOf(1L, 3L, 2L), result.map { it.entryId })
    }

    @Test
    fun `title sorts ascending and case-insensitively`() {
        val result = filterAndSort(items, null, "", SortOrder.TITLE)
        assertEquals(listOf(1L, 2L, 3L), result.map { it.entryId })
    }
}
