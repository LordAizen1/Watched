package com.mohdk.watched.data.backup

import com.mohdk.watched.data.local.FakeMovieSnapshotDao
import com.mohdk.watched.data.local.FakeUserEntryDao
import com.mohdk.watched.data.local.MovieSnapshotEntity
import com.mohdk.watched.data.local.TransactionRunner
import com.mohdk.watched.data.local.UserEntryEntity
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LibraryBackupTest {

    /** One phone's worth of storage. */
    private class Library {
        val snapshots = FakeMovieSnapshotDao()
        val entries = FakeUserEntryDao(snapshots)
        val backup = LibraryBackup(
            snapshots,
            entries,
            object : TransactionRunner {
                override suspend fun run(block: suspend () -> Unit) = block()
            },
        )

        suspend fun add(
            id: Int,
            status: Status,
            type: MediaType = MediaType.MOVIE,
            season: Int? = null,
            episode: Int? = null,
        ) {
            snapshots.upsert(
                MovieSnapshotEntity(id, type, "title $id", 2020, "/p$id.jpg", "story", listOf("Drama", "Action"), 0L, "hi"),
            )
            entries.upsert(
                UserEntryEntity(
                    tmdbId = id,
                    mediaType = type,
                    status = status,
                    watchedDate = if (status == Status.WATCHED) LocalDate.of(2026, 3, 4) else null,
                    addedDate = LocalDate.of(2026, 1, 2),
                    progressSeason = season,
                    progressEpisode = episode,
                ),
            )
        }
    }

    @Test
    fun `an export restores into an empty library with nothing lost`() = runTest {
        val old = Library()
        old.add(1, Status.WATCHED)
        old.add(2, Status.WATCHING, MediaType.TV, season = 2, episode = 5)
        old.add(3, Status.WATCHLIST)
        val fresh = Library()

        val result = fresh.backup.restore(old.backup.export("Kaif"))

        assertEquals(3, result.titles)
        assertEquals("Kaif", result.name)
        assertEquals(old.entries.getAll().map { it.copy(id = 0) }, fresh.entries.getAll().map { it.copy(id = 0) })
        assertEquals(
            old.snapshots.snapshots.value.mapValues { it.value.copy(cachedAt = 0L) },
            fresh.snapshots.snapshots.value.mapValues { it.value.copy(cachedAt = 0L) },
        )
    }

    @Test
    fun `restoring replaces matching titles without duplicating and keeps the others`() = runTest {
        val old = Library()
        old.add(1, Status.WATCHED)
        val current = Library()
        current.add(1, Status.WATCHLIST)
        current.add(9, Status.WATCHLIST)
        val text = old.backup.export(null)

        current.backup.restore(text)
        current.backup.restore(text)

        val all = current.entries.getAll()
        assertEquals(2, all.size)
        assertEquals(Status.WATCHED, all.single { it.tmdbId == 1 }.status)
        assertEquals(Status.WATCHLIST, all.single { it.tmdbId == 9 }.status)
    }

    @Test
    fun `a movie and a show sharing an id stay separate`() = runTest {
        val old = Library()
        old.add(5, Status.WATCHED, MediaType.MOVIE)
        old.add(5, Status.WATCHING, MediaType.TV)
        val fresh = Library()

        fresh.backup.restore(old.backup.export(null))

        assertEquals(2, fresh.entries.getAll().size)
    }

    private suspend fun rejection(text: String): Pair<String, Int> {
        val library = Library()
        val message = try {
            library.backup.restore(text)
            ""
        } catch (e: BackupException) {
            e.message.orEmpty()
        }
        return message to library.entries.getAll().size
    }

    @Test
    fun `random text and other JSON are refused`() = runTest {
        listOf("hello", "", "{}", "[1,2]", """{"app":"other","version":1,"titles":[]}""").forEach { text ->
            assertTrue(text, rejection(text).first.contains("not a Watched backup"))
        }
    }

    @Test
    fun `a backup from a newer version is refused`() = runTest {
        val (message, _) = rejection("""{"app":"watched","version":99,"titles":[]}""")

        assertTrue(message.contains("newer version"))
    }

    @Test
    fun `one damaged title means nothing is written`() = runTest {
        val text = """
            {"app":"watched","version":1,"titles":[
              {"tmdbId":1,"mediaType":"MOVIE","status":"WATCHED","addedDate":"2026-01-01","title":"fine"},
              {"tmdbId":2,"mediaType":"MOVIE","status":"WATCHED","addedDate":"yesterday","title":"broken"}
            ]}
        """

        val (message, saved) = rejection(text)

        assertTrue(message.contains("broken"))
        assertEquals(0, saved)
    }
}
