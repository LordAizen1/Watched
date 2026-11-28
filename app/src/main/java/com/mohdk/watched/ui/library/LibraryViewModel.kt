package com.mohdk.watched.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.profile.ProfileRepository
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.WatchAvailability
import com.mohdk.watched.domain.model.ShowInfo
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.languageName
import com.mohdk.watched.domain.model.UserMovie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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

    // Null until the opening tab is chosen from what is in the library.
    private val tab = MutableStateFlow<Status?>(null)
    private val controls = MutableStateFlow(Controls())

    private data class Library(
        val watching: List<UserMovie>,
        val watchlist: List<UserMovie>,
        val watched: List<UserMovie>,
        val shows: Map<Int, ShowInfo>,
        val availability: Map<MediaKey, WatchAvailability>,
    )

    // Combine the library flows first so the main combine stays within five inputs.
    private val library: Flow<Library> =
        combine(
            repository.observeLibrary(Status.WATCHING),
            repository.observeLibrary(Status.WATCHLIST),
            repository.observeLibrary(Status.WATCHED),
            repository.observeShows(),
            repository.observeAvailability(),
        ) { watching, watchlist, watched, shows, availability ->
            Library(watching, watchlist, watched, shows, availability)
        }

    init {
        // Open on Watching when something is in progress, otherwise on Watched. Decided once, so
        // the tab does not jump away later when the last show is finished.
        viewModelScope.launch {
            val watching = repository.observeLibrary(Status.WATCHING).first()
            tab.compareAndSet(null, if (watching.isEmpty()) Status.WATCHED else Status.WATCHING)
        }
        // Titles saved before language was tracked get it filled in from TMDB, once, in the
        // background. New titles already carry it, so this is a quick no-op after the first run.
        viewModelScope.launch { repository.fillMissingLanguages() }
        // Where to watch is looked up for new titles as they arrive, so the filter covers them.
        viewModelScope.launch {
            repository.observeLibraryStatuses()
                .map { it.keys }
                .distinctUntilChanged()
                .collect { repository.refreshLibraryAvailability() }
        }
        // A series newly added to Watching gets its episode counts straight away.
        viewModelScope.launch {
            repository.observeLibrary(Status.WATCHING)
                .map { items -> items.map { it.movie.key }.toSet() }
                .distinctUntilChanged()
                .collect { repository.refreshWatchingShows() }
        }
    }

    val uiState: StateFlow<LibraryUiState> =
        combine(library, tab.filterNotNull(), controls, profileRepository.profile) { library, tab, controls, profile ->
            val source = when (tab) {
                Status.WATCHING -> library.watching
                Status.WATCHLIST -> library.watchlist
                Status.WATCHED -> library.watched
            }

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
            val availableProviders = providersFor(typed, library.availability)
            val providerIds = availableProviders.map { it.id }.toSet()
            val filter = controls.filter.copy(
                providers = controls.filter.providers.intersect(providerIds),
                genres = controls.filter.genres.filterTo(mutableSetOf()) { it in availableGenres },
                decade = controls.filter.decade?.takeIf { it in availableDecades },
                language = controls.filter.language?.takeIf { it in availableLanguages },
            )

            // Only watched titles have a watch date, so that sort only applies on the Watched tab.
            val sort = if (tab != Status.WATCHED && controls.sort == SortOrder.WATCH_DATE) {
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
                featured = recentlyWatched(library.watched, FEATURED_COUNT),
                shows = library.shows,
                grid = filterAndSort(source, filter, controls.query, sort, ascending, library.availability),
                availableProviders = availableProviders,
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

    fun toggleProvider(id: Int) {
        controls.update {
            val providers = if (id in it.filter.providers) it.filter.providers - id else it.filter.providers + id
            it.copy(filter = it.filter.copy(providers = providers))
        }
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

    /** Called when the screen comes to the front. Only out-of-date answers are fetched again. */
    fun refresh() {
        viewModelScope.launch { repository.refreshWatchingShows() }
        viewModelScope.launch { repository.refreshLibraryAvailability() }
    }

    fun removeEntry(entryId: Long) {
        viewModelScope.launch { repository.removeFromLibrary(entryId) }
    }

    private companion object {
        const val FEATURED_COUNT = 5
    }
}
