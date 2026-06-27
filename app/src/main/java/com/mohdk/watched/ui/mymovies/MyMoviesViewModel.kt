package com.mohdk.watched.ui.mymovies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class MyMoviesViewModel @Inject constructor(
    repository: MovieRepository,
) : ViewModel() {

    private val tab = MutableStateFlow(Status.WATCHED)
    private val selectedGenre = MutableStateFlow<String?>(null)
    private val sort = MutableStateFlow(SortOrder.DATE_ADDED)

    private val watched = repository.observeLibrary(Status.WATCHED)
    private val watchlist = repository.observeLibrary(Status.WATCHLIST)

    val uiState: StateFlow<MyMoviesUiState> =
        combine(watched, watchlist, tab, selectedGenre, sort) { watched, watchlist, tab, genre, sort ->
            val source = if (tab == Status.WATCHED) watched else watchlist
            val genres = source.flatMap { it.movie.genres }.distinct().sorted()
            // Drop a stale genre selection that the current tab does not contain.
            val activeGenre = genre?.takeIf { it in genres }
            val filtered = if (activeGenre == null) source
            else source.filter { activeGenre in it.movie.genres }
            val grid = filtered.sortedWith(comparatorFor(sort))
            val featured = when (tab) {
                Status.WATCHED -> source.sortedByDescending { it.rating ?: -1 }
                Status.WATCHLIST -> source.sortedByDescending { it.addedDate }
            }.take(FEATURED_COUNT)

            MyMoviesUiState(
                tab = tab,
                genres = genres,
                selectedGenre = activeGenre,
                sort = sort,
                featured = featured,
                grid = grid,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyMoviesUiState())

    fun selectTab(status: Status) {
        tab.value = status
        selectedGenre.value = null
    }

    fun selectGenre(genre: String?) {
        selectedGenre.value = genre
    }

    fun setSort(order: SortOrder) {
        sort.value = order
    }

    private fun comparatorFor(order: SortOrder): Comparator<UserMovie> = when (order) {
        SortOrder.DATE_ADDED -> compareByDescending { it.addedDate }
        SortOrder.WATCH_DATE -> compareByDescending { it.watchedDate ?: LocalDate.MIN }
        SortOrder.RATING -> compareByDescending { it.rating ?: -1 }
        SortOrder.TITLE -> compareBy { it.movie.title.lowercase() }
    }

    private companion object {
        const val FEATURED_COUNT = 5
    }
}
