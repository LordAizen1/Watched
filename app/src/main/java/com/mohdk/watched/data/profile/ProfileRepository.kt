package com.mohdk.watched.data.profile

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mohdk.watched.domain.model.Profile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

private val Context.profileDataStore by preferencesDataStore(name = "profile")

private val DISPLAY_NAME = stringPreferencesKey("display_name")
private val AVATAR_PATH = stringPreferencesKey("avatar_path")
private const val DEFAULT_NAME = "Guest"

/**
 * Stores the local profile in DataStore. The avatar photo is copied into the app's files
 * directory so it persists and we own it (no content-uri permission to keep alive).
 */
@Singleton
class ProfileRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val profile: Flow<Profile> = context.profileDataStore.data.map { prefs ->
        Profile(
            displayName = prefs[DISPLAY_NAME] ?: DEFAULT_NAME,
            avatarPath = prefs[AVATAR_PATH],
        )
    }

    suspend fun setDisplayName(name: String) {
        val trimmed = name.trim().ifBlank { DEFAULT_NAME }
        context.profileDataStore.edit { it[DISPLAY_NAME] = trimmed }
    }

    suspend fun setAvatar(uri: Uri) = withContext(Dispatchers.IO) {
        val old = context.profileDataStore.data.first()[AVATAR_PATH]
        // New filename each time so Coil does not serve a stale cached image.
        val file = File(context.filesDir, "avatar_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        context.profileDataStore.edit { it[AVATAR_PATH] = file.absolutePath }
        old?.let { runCatching { File(it).delete() } }
    }
}
