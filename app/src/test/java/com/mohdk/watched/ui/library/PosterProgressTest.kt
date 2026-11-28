package com.mohdk.watched.ui.library

import com.mohdk.watched.domain.model.EpisodeRef
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.Season
import com.mohdk.watched.domain.model.ShowInfo
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PosterProgressTest {

    private val today = LocalDate.of(2026, 11, 28)

    private fun item(type: MediaType, progress: Progress?) = UserMovie(
        entryId = 1,
        movie = Movie(1, type, "title", 2020, null, null, emptyList()),
        status = Status.WATCHING,
        watchedDate = null,
        addedDate = today,
        progress = progress,
    )

    private val show = ShowInfo(
        seasons = listOf(Season(1, 4, LocalDate.of(2020, 1, 1))),
        lastAired = EpisodeRef(1, 4, null),
        nextToAir = EpisodeRef(2, 1, LocalDate.of(2026, 12, 4)),
        ended = false,
    )

    @Test
    fun `movies have no progress`() {
        assertNull(posterProgress(item(MediaType.MOVIE, null), show, today))
    }

    @Test
    fun `a series in progress shows its position and bar`() {
        val card = posterProgress(item(MediaType.TV, Progress(1, 1)), show, today)!!

        assertEquals("S1 · E1", card.label)
        assertEquals(0.25f, card.fraction!!, 1e-4f)
    }

    @Test
    fun `caught up shows the next date`() {
        val card = posterProgress(item(MediaType.TV, Progress(1, 4)), show, today)!!

        assertEquals("Next 4 Dec", card.label)
    }

    @Test
    fun `a finished show says so`() {
        val card = posterProgress(item(MediaType.TV, Progress(1, 4)), show.copy(ended = true), today)!!

        assertEquals("Finished", card.label)
    }

    @Test
    fun `without episode counts there is no bar`() {
        val card = posterProgress(item(MediaType.TV, null), show = null, today = today)!!

        assertEquals("Not started", card.label)
        assertNull(card.fraction)
    }
}
