package com.mohdk.watched.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.profile.ProfileRepository
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: MovieRepository,
    profileRepository: ProfileRepository,
) : ViewModel() {

    private val tab = MutableStateFlow(Status.WATCHED)
    private val query = MutableStateFlow("")
    private val selectedGenre = MutableStateFlow<String?>(null)
    private val sort = MutableStateFlow(SortOrder.DATE_ADDED)

    // Combine the two library flows first so the main combine stays within five inputs.
    private val library: Flow<Pair<List<UserMovie>, List<UserMovie>>> =
        combine(
            repository.observeLibrary(Status.WATCHED),
            repository.observeLibrary(Status.WATCHLIST),
        ) { watched, watchlist -> watched to watchlist }

    private data class Filters(val genre: String?, val sort: SortOrder, val query: String)

    private val filters: Flow<Filters> =
        combine(selectedGenre, sort, query) { genre, sort, query -> Filters(genre, sort, query) }

    val uiState: StateFlow<LibraryUiState> =
        combine(library, tab, filters, profileRepository.profile) { (watched, watchlist), tab, filters, profile ->
            val source = if (tab == Status.WATCHED) watched else watchlist
            val genres = source.flatMap { it.movie.genres }.distinct().sorted()
            // Drop a stale genre selection that the current tab does not contain.
            val activeGenre = filters.genre?.takeIf { it in genres }
            val q = filters.query.trim()
            val grid = source
                .filter { activeGenre == null || activeGenre in it.movie.genres }
                .filter { q.isBlank() || it.movie.title.contains(q, ignoreCase = true) }
                .sortedWith(comparatorFor(filters.sort))
            val featured = when (tab) {
                Status.WATCHED -> source.sortedByDescending { it.rating ?: -1 }
                Status.WATCHLIST -> source.sortedByDescending { it.addedDate }
            }.take(FEATURED_COUNT)

            LibraryUiState(
                tab = tab,
                query = filters.query,
                genres = genres,
                selectedGenre = activeGenre,
                sort = filters.sort,
                featured = featured,
                grid = grid,
                profile = profile,
                isLoading = false,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun selectTab(status: Status) {
        tab.value = status
        selectedGenre.value = null
    }

    fun onQueryChange(text: String) {
        query.value = text
    }

    fun selectGenre(genre: String?) {
        selectedGenre.value = genre
    }

    fun setSort(order: SortOrder) {
        sort.value = order
    }

    fun moveStatus(entryId: Long, status: Status) {
        viewModelScope.launch { repository.updateStatus(entryId, status) }
    }

    fun removeEntry(entryId: Long) {
        viewModelScope.launch { repository.removeFromLibrary(entryId) }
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
