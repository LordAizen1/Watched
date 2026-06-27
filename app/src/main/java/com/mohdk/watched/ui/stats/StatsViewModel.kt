package com.mohdk.watched.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.stats.StatsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(
    movieRepository: MovieRepository,
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = combine(
        movieRepository.observeLibrary(Status.WATCHED),
        movieRepository.observeLibrary(Status.WATCHLIST),
    ) { watched, watchlist ->
        StatsUiState(
            stats = StatsCalculator.compute(watched = watched, watchlistCount = watchlist.size),
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())
}
