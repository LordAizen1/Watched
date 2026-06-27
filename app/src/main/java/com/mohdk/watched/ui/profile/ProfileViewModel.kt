package com.mohdk.watched.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.profile.ProfileRepository
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.Status
import dagger.hilt.android.lifecycle.HiltViewModel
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
    movieRepository: MovieRepository,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = combine(
        profileRepository.profile,
        movieRepository.observeLibrary(Status.WATCHED),
        movieRepository.observeLibrary(Status.WATCHLIST),
    ) { profile, watched, watchlist ->
        val year = LocalDate.now().year
        ProfileUiState(
            profile = profile,
            watchedCount = watched.size,
            watchlistCount = watchlist.size,
            thisYearCount = watched.count { it.watchedDate?.year == year },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun onNameChange(name: String) {
        viewModelScope.launch { profileRepository.setDisplayName(name) }
    }

    fun onAvatarPicked(uri: Uri) {
        viewModelScope.launch { profileRepository.setAvatar(uri) }
    }
}
