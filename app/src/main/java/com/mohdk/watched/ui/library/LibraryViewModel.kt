package com.mohdk.watched.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.profile.ProfileRepository
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.languageName
import com.mohdk.watched.domain.model.UserMovie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: MovieRepository,
    profileRepository: ProfileRepository,
) : ViewModel() {

    /** Everything the user can change about the list, kept together so it updates atomically. */
    private data class Controls(
        val query: String = "",
        val filter: LibraryFilter = LibraryFilter(),
        val sort: SortOrder = SortOrder.DATE_ADDED,
        val ascending: Boolean = SortOrder.DATE_ADDED.defaultAscending,
    )

    private val tab = MutableStateFlow(Status.WATCHED)
    private val controls = MutableStateFlow(Controls())

    // Combine the two library flows first so the main combine stays within five inputs.
    private val library: Flow<Pair<List<UserMovie>, List<UserMovie>>> =
        combine(
            repository.observeLibrary(Status.WATCHED),
            repository.observeLibrary(Status.WATCHLIST),
        ) { watched, watchlist -> watched to watchlist }

    init {
        // Titles saved before language was tracked get it filled in from TMDB, once, in the
        // background. New titles already carry it, so this is a quick no-op after the first run.
        viewModelScope.launch { repository.fillMissingLanguages() }
    }

    val uiState: StateFlow<LibraryUiState> =
        combine(library, tab, controls, profileRepository.profile) { (watched, watchlist), tab, controls, profile ->
            val source = if (tab == Status.WATCHED) watched else watchlist

            // The sheet only offers genres and decades that exist for the chosen media type, and a
            // selection that no longer exists (type changed, or tab switched) is dropped.
            val typed = source.filter { controls.filter.type == null || it.movie.mediaType == controls.filter.type }
            val availableGenres = typed.flatMap { it.movie.genres }.distinct().sorted()
            val availableDecades = typed.mapNotNull { it.movie.year?.let(::decadeOf) }.distinct().sortedDescending()
            // Most common language first, so the one you watch most is the first chip.
            val availableLanguages = typed.mapNotNull { it.movie.language }
                .groupingBy { it }.eachCount().entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { languageName(it.key) })
                .map { it.key }
            val filter = controls.filter.copy(
                genres = controls.filter.genres.filterTo(mutableSetOf()) { it in availableGenres },
                decade = controls.filter.decade?.takeIf { it in availableDecades },
                language = controls.filter.language?.takeIf { it in availableLanguages },
            )

            // Watchlist titles have no watch date, so that sort only applies on the Watched tab.
            val sort = if (tab == Status.WATCHLIST && controls.sort == SortOrder.WATCH_DATE) {
                SortOrder.DATE_ADDED
            } else {
                controls.sort
            }
            val ascending = if (sort == controls.sort) controls.ascending else sort.defaultAscending

            LibraryUiState(
                tab = tab,
                query = controls.query,
                filter = filter,
                availableGenres = availableGenres,
                availableDecades = availableDecades,
                availableLanguages = availableLanguages,
                sort = sort,
                ascending = ascending,
                featured = recentlyWatched(watched, FEATURED_COUNT),
                grid = filterAndSort(source, filter, controls.query, sort, ascending),
                tabTotal = source.size,
                profile = profile,
                isLoading = false,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun selectTab(status: Status) {
        tab.value = status
    }

    fun onQueryChange(text: String) {
        controls.update { it.copy(query = text) }
    }

    fun setType(type: MediaType?) {
        controls.update { it.copy(filter = it.filter.copy(type = type)) }
    }

    fun toggleGenre(genre: String) {
        controls.update {
            val genres = if (genre in it.filter.genres) it.filter.genres - genre else it.filter.genres + genre
            it.copy(filter = it.filter.copy(genres = genres))
        }
    }

    fun setDecade(decade: Int?) {
        controls.update { it.copy(filter = it.filter.copy(decade = decade)) }
    }

    fun setLanguage(language: String?) {
        controls.update { it.copy(filter = it.filter.copy(language = language)) }
    }

    fun clearFilters() {
        controls.update { it.copy(filter = LibraryFilter()) }
    }

    /** Pick a sort. Picking the one already active flips its direction, like most list apps. */
    fun selectSort(order: SortOrder) {
        controls.update {
            if (it.sort == order) it.copy(ascending = !it.ascending)
            else it.copy(sort = order, ascending = order.defaultAscending)
        }
    }

    fun setAscending(ascending: Boolean) {
        controls.update { it.copy(ascending = ascending) }
    }

    fun moveStatus(entryId: Long, status: Status) {
        viewModelScope.launch { repository.updateStatus(entryId, status) }
    }

    fun removeEntry(entryId: Long) {
        viewModelScope.launch { repository.removeFromLibrary(entryId) }
    }

    private companion object {
        const val FEATURED_COUNT = 5
    }
}
