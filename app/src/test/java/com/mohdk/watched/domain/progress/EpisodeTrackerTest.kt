package com.mohdk.watched.domain.progress

import com.mohdk.watched.domain.model.EpisodeRef
import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.Season
import com.mohdk.watched.domain.model.ShowInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class EpisodeTrackerTest {

    private val today = LocalDate.of(2026, 11, 28)

    private fun season(number: Int, count: Int, airDate: LocalDate? = LocalDate.of(2020, 1, 1)) =
        Season(number, count, airDate)

    /** Specials, a full first season of 3, and a second season of 4 with only 2 aired. */
    private val ongoing = ShowInfo(
        seasons = listOf(season(0, 5), season(1, 3), season(2, 4), season(3, 0, null)),
        lastAired = EpisodeRef(2, 2, null),
        nextToAir = EpisodeRef(2, 3, LocalDate.of(2026, 12, 4)),
        ended = false,
    )

    private val ended = ShowInfo(
        seasons = listOf(season(1, 2), season(2, 2)),
        lastAired = EpisodeRef(2, 2, null),
        nextToAir = null,
        ended = true,
    )

    private val aired = EpisodeTracker.airedSeasons(ongoing, today)

    @Test
    fun `aired seasons drop specials and cap the running season at the last aired episode`() {
        assertEquals(listOf(1 to 3, 2 to 2), aired.map { it.number to it.episodeCount })
        assertEquals(5, EpisodeTracker.totalCount(aired))
    }

    @Test
    fun `when the last aired episode is a special, season air dates decide`() {
        val show = ongoing.copy(
            seasons = listOf(season(1, 3), season(2, 4, LocalDate.of(2027, 1, 1))),
            lastAired = EpisodeRef(0, 1, null),
        )
        assertEquals(listOf(1), EpisodeTracker.airedSeasons(show, today).map { it.number })
    }

    @Test
    fun `absolute episode numbering does not push a season past its own count`() {
        val show = ongoing.copy(seasons = listOf(season(1, 10)), lastAired = EpisodeRef(1, 900, null))
        assertEquals(10, EpisodeTracker.totalCount(EpisodeTracker.airedSeasons(show, today)))
    }

    @Test
    fun `next moves one episode forward`() {
        assertEquals(Progress(1, 1), EpisodeTracker.next(Progress.START, aired))
        assertEquals(Progress(1, 3), EpisodeTracker.next(Progress(1, 2), aired))
    }

    @Test
    fun `next rolls over into the following season`() {
        assertEquals(Progress(2, 1), EpisodeTracker.next(Progress(1, 3), aired))
    }

    @Test
    fun `next stops at the last aired episode`() {
        assertNull(EpisodeTracker.next(Progress(2, 2), aired))
    }

    @Test
    fun `with unknown counts next keeps counting`() {
        assertEquals(Progress(4, 8), EpisodeTracker.next(Progress(4, 7), emptyList()))
    }

    @Test
    fun `watched count adds earlier seasons to the current position`() {
        assertEquals(0, EpisodeTracker.watchedCount(Progress.START, aired))
        assertEquals(4, EpisodeTracker.watchedCount(Progress(2, 1), aired))
        assertEquals(5, EpisodeTracker.watchedCount(Progress(7, 9), aired))
    }

    @Test
    fun `standing is in progress while episodes remain`() {
        assertEquals(ShowStanding.InProgress, EpisodeTracker.standing(Progress(2, 1), ongoing, today))
        assertEquals(ShowStanding.InProgress, EpisodeTracker.standing(Progress(9, 9), null, today))
    }

    @Test
    fun `caught up on an ongoing show carries the next air date`() {
        assertEquals(
            ShowStanding.CaughtUp(LocalDate.of(2026, 12, 4)),
            EpisodeTracker.standing(Progress(2, 2), ongoing, today),
        )
    }

    @Test
    fun `a next air date that has passed is not shown`() {
        val later = LocalDate.of(2026, 12, 20)
        assertEquals(ShowStanding.CaughtUp(null), EpisodeTracker.standing(Progress(2, 2), ongoing, later))
    }

    @Test
    fun `last episode of an ended show is finished`() {
        assertEquals(ShowStanding.Finished, EpisodeTracker.standing(Progress(2, 2), ended, today))
    }

    @Test
    fun `stepping seasons lands on the first episode and stays in range`() {
        assertEquals(Progress(2, 1), EpisodeTracker.stepSeason(Progress(1, 2), 1, aired))
        assertEquals(Progress(1, 1), EpisodeTracker.stepSeason(Progress(2, 2), -1, aired))
        assertEquals(Progress(2, 2), EpisodeTracker.stepSeason(Progress(2, 2), 1, aired))
        assertEquals(Progress(1, 2), EpisodeTracker.stepSeason(Progress(1, 2), -1, aired))
    }

    @Test
    fun `forward rolls into the next season and stops at the last aired episode`() {
        assertEquals(Progress(1, 2), EpisodeTracker.forward(Progress(1, 1), aired))
        assertEquals(Progress(2, 1), EpisodeTracker.forward(Progress(1, 3), aired))
        assertEquals(Progress(2, 2), EpisodeTracker.forward(Progress(2, 2), aired))
    }

    @Test
    fun `back returns to the end of the previous season and stops at not started`() {
        assertEquals(Progress(2, 1), EpisodeTracker.back(Progress(2, 2), aired))
        assertEquals(Progress(1, 3), EpisodeTracker.back(Progress(2, 1), aired))
        assertEquals(Progress(1, 0), EpisodeTracker.back(Progress(1, 1), aired))
        assertEquals(Progress(1, 0), EpisodeTracker.back(Progress(1, 0), aired))
    }

    @Test
    fun `back with unknown counts stays inside a later season`() {
        assertEquals(Progress(3, 1), EpisodeTracker.back(Progress(3, 2), emptyList()))
        assertEquals(Progress(3, 1), EpisodeTracker.back(Progress(3, 1), emptyList()))
        assertEquals(Progress(1, 0), EpisodeTracker.back(Progress(1, 1), emptyList()))
    }

    @Test
    fun `label reads as season and episode`() {
        assertEquals("Not started", EpisodeTracker.label(Progress.START))
        assertEquals("S2 · E5", EpisodeTracker.label(Progress(2, 5)))
    }
}
