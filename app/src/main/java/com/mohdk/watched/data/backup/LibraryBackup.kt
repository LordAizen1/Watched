package com.mohdk.watched.data.backup

import com.mohdk.watched.data.local.MovieSnapshotDao
import com.mohdk.watched.data.local.MovieSnapshotEntity
import com.mohdk.watched.data.local.TransactionRunner
import com.mohdk.watched.data.local.UserEntryDao
import com.mohdk.watched.data.local.UserEntryEntity
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject

/** The picked file is not a backup this build can read. [message] is safe to show the user. */
class BackupException(message: String) : Exception(message)

/** What a restore brought in. [name] is the profile name saved in the file, if any. */
data class RestoreResult(val titles: Int, val name: String?)

/**
 * Turns the library into backup text and back. Knows nothing about files or Android, so it can be
 * tested on its own.
 */
class LibraryBackup @Inject constructor(
    private val snapshotDao: MovieSnapshotDao,
    private val entryDao: UserEntryDao,
    private val transaction: TransactionRunner,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    suspend fun export(name: String?): String {
        val titles = entryDao.getAll().mapNotNull { entry ->
            val facts = snapshotDao.getByKey(entry.tmdbId, entry.mediaType) ?: return@mapNotNull null
            BackupTitle(
                tmdbId = entry.tmdbId,
                mediaType = entry.mediaType.name,
                status = entry.status.name,
                addedDate = entry.addedDate.toString(),
                watchedDate = entry.watchedDate?.toString(),
                progressSeason = entry.progressSeason,
                progressEpisode = entry.progressEpisode,
                title = facts.title,
                year = facts.year,
                posterPath = facts.posterPath,
                synopsis = facts.synopsis,
                genres = facts.genres,
                language = facts.originalLanguage,
            )
        }
        return json.encodeToString(BackupFile.serializer(), BackupFile(BACKUP_APP, BACKUP_VERSION, name, titles))
    }

    /**
     * Add every title in [text] to the library. A title already there takes the backup's version,
     * and titles not in the file are left alone. The whole file is checked before anything is
     * written, and the writes are one transaction, so a bad file changes nothing.
     */
    suspend fun restore(text: String): RestoreResult {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: IllegalArgumentException) {
            // SerializationException is a subclass, so this covers any unreadable text.
            throw BackupException("That file is not a Watched backup.")
        }
        if (file.app != BACKUP_APP) throw BackupException("That file is not a Watched backup.")
        if (file.version > BACKUP_VERSION) {
            throw BackupException("That backup comes from a newer version of Watched. Update the app first.")
        }
        val rows = file.titles.map { it.toRows() }

        transaction.run {
            for ((snapshot, entry) in rows) {
                snapshotDao.upsert(snapshot)
                // Reuse the existing row id so the entry is updated rather than duplicated.
                val existing = entryDao.getByKey(entry.tmdbId, entry.mediaType)
                entryDao.upsert(entry.copy(id = existing?.id ?: 0))
            }
        }
        return RestoreResult(rows.size, file.name)
    }

    private fun BackupTitle.toRows(): Pair<MovieSnapshotEntity, UserEntryEntity> = try {
        val type = MediaType.valueOf(mediaType)
        MovieSnapshotEntity(
            tmdbId = tmdbId,
            mediaType = type,
            title = title,
            year = year,
            posterPath = posterPath,
            synopsis = synopsis,
            genres = genres,
            cachedAt = System.currentTimeMillis(),
            originalLanguage = language,
        ) to UserEntryEntity(
            tmdbId = tmdbId,
            mediaType = type,
            status = Status.valueOf(status),
            watchedDate = watchedDate?.let(LocalDate::parse),
            addedDate = LocalDate.parse(addedDate),
            progressSeason = progressSeason,
            progressEpisode = progressEpisode,
        )
    } catch (e: RuntimeException) {
        // An unknown list or type name, or a date that will not parse.
        throw BackupException("That backup is damaged: \"$title\" could not be read.")
    }
}
