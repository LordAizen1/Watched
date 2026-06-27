package com.mohdk.watched.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.TitleDetail
import com.mohdk.watched.ui.nav.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MovieRepository,
) : ViewModel() {

    private val key: MediaKey = MediaKey(
        tmdbId = savedStateHandle.get<Int>(Routes.DETAIL_ARG_TMDB_ID) ?: -1,
        mediaType = savedStateHandle.get<String>(Routes.DETAIL_ARG_MEDIA_TYPE)
            ?.let { runCatching { MediaType.valueOf(it) }.getOrNull() } ?: MediaType.MOVIE,
    )

    val title: StateFlow<TitleDetail?> =
        repository.observeTitle(key)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // The personal-layer actions only apply once the title is logged, so they read the entry id
    // off the current state and no-op if it is not in the library.
    private val entryId: Long? get() = title.value?.entry?.entryId

    fun add(status: Status) {
        val movie = title.value?.movie ?: return
        viewModelScope.launch { repository.addToLibrary(movie, status) }
    }

    fun onRate(rating: Int) {
        val id = entryId ?: return
        viewModelScope.launch { repository.updateRating(id, rating) }
    }

    fun onNotesChange(notes: String) {
        val id = entryId ?: return
        viewModelScope.launch { repository.updateNotes(id, notes.ifBlank { null }) }
    }

    fun moveStatus(status: Status) {
        val id = entryId ?: return
        viewModelScope.launch { repository.updateStatus(id, status) }
    }

    fun remove() {
        val id = entryId ?: return
        viewModelScope.launch { repository.removeFromLibrary(id) }
    }
}
