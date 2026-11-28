package com.mohdk.watched.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.backup.BackupException
import com.mohdk.watched.data.backup.BackupFiles
import com.mohdk.watched.data.profile.ProfileRepository
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.Status
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val backupFiles: BackupFiles,
    movieRepository: MovieRepository,
) : ViewModel() {

    private data class BackupStatus(val busy: Boolean = false, val message: String? = null)

    private val backupStatus = MutableStateFlow(BackupStatus())

    val uiState: StateFlow<ProfileUiState> = combine(
        profileRepository.profile,
        movieRepository.observeLibrary(Status.WATCHED),
        movieRepository.observeLibrary(Status.WATCHLIST),
        backupStatus,
    ) { profile, watched, watchlist, backup ->
        val year = LocalDate.now().year
        ProfileUiState(
            profile = profile,
            watchedCount = watched.size,
            watchlistCount = watchlist.size,
            thisYearCount = watched.count { it.watchedDate?.year == year },
            backupBusy = backup.busy,
            backupMessage = backup.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun onNameChange(name: String) {
        viewModelScope.launch { profileRepository.setDisplayName(name) }
    }

    fun onAvatarPicked(uri: Uri) {
        viewModelScope.launch { profileRepository.setAvatar(uri) }
    }

    fun exportBackup(destination: Uri) = runBackup("Could not save the backup.") {
        backupFiles.export(destination)
        "Backup saved."
    }

    fun importBackup(source: Uri) = runBackup("Could not read that file.") {
        val count = backupFiles.restore(source).titles
        if (count == 1) "Imported 1 title." else "Imported $count titles."
    }

    private fun runBackup(failure: String, work: suspend () -> String) {
        if (backupStatus.value.busy) return
        backupStatus.value = BackupStatus(busy = true)
        viewModelScope.launch {
            val message = try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupException) {
                e.message ?: failure
            } catch (e: Exception) {
                // File providers can fail in many ways; none of them should crash the app.
                failure
            }
            backupStatus.value = BackupStatus(message = message)
        }
    }
}
