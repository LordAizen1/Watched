package com.mohdk.watched.ui.mymovies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MyMoviesViewModel @Inject constructor(
    repository: MovieRepository,
) : ViewModel() {

    val watched: StateFlow<List<UserMovie>> =
        repository.observeLibrary(Status.WATCHED)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val watchlist: StateFlow<List<UserMovie>> =
        repository.observeLibrary(Status.WATCHLIST)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
