package com.mohdk.watched.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: MovieRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    val queryText: StateFlow<String> = query.asStateFlow()

    private val mediaType = MutableStateFlow(MediaType.MOVIE)
    val selectedMediaType: StateFlow<MediaType> = mediaType.asStateFlow()

    // Debounce keystrokes so we fire one request after the user pauses, not per character.
    private val debouncedQuery: Flow<String> = query
        .debounce(DEBOUNCE_MS)
        .map { it.trim() }
        .distinctUntilChanged()

    // Re-run whenever the text (debounced) or the Movies/Shows toggle changes.
    val uiState: StateFlow<SearchUiState> =
        combine(debouncedQuery, mediaType) { q, type -> q to type }
            .flatMapLatest { (q, type) ->
                flow {
                    emit(SearchUiState.Loading)
                    // Blank query shows TMDB popular so the screen is never empty.
                    val results = if (q.isBlank()) repository.popular(type) else repository.search(q, type)
                    emit(
                        if (results.isEmpty()) SearchUiState.NoResults
                        else SearchUiState.Results(results),
                    )
                }.catch { e ->
                    emit(SearchUiState.Error(e.message ?: "Could not load results"))
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState.Loading)

    // Current status per title key so each result row can show whether it is already added.
    val libraryStatuses: StateFlow<Map<MediaKey, Status>> =
        repository.observeLibraryStatuses()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun onQueryChange(text: String) {
        query.value = text
    }

    fun onMediaTypeChange(type: MediaType) {
        mediaType.value = type
    }

    fun add(movie: Movie, status: Status) {
        viewModelScope.launch { repository.addToLibrary(movie, status) }
    }

    /** Hold a result's facts in memory before opening its detail screen (nothing is logged yet). */
    fun onOpen(movie: Movie) {
        repository.rememberBrowsed(movie)
    }

    private companion object {
        const val DEBOUNCE_MS = 350L
    }
}
