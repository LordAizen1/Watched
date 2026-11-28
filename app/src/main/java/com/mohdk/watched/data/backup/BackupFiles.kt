package com.mohdk.watched.data.backup

import android.content.Context
import android.net.Uri
import com.mohdk.watched.data.profile.ProfileRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/** Reads and writes backups at the places the user picks with the system file chooser. */
class BackupFiles @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backup: LibraryBackup,
    private val profileRepository: ProfileRepository,
) {
    suspend fun export(destination: Uri) = withContext(Dispatchers.IO) {
        val text = backup.export(profileRepository.profile.first().displayName)
        // "wt" truncates, so saving over a longer file does not leave its tail behind.
        val stream = context.contentResolver.openOutputStream(destination, "wt")
            ?: throw IOException("Could not open the file")
        stream.use { it.write(text.toByteArray()) }
    }

    suspend fun restore(source: Uri): RestoreResult = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(source)
            ?: throw IOException("Could not open the file")
        val result = backup.restore(stream.use { it.readBytes().decodeToString() })
        result.name?.let { profileRepository.setDisplayName(it) }
        result
    }
}
