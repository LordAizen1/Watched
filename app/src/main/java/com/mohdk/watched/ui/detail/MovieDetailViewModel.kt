package com.mohdk.watched.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.ShowInfo
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.TitleDetail
import com.mohdk.watched.domain.model.WatchAvailability
import com.mohdk.watched.ui.nav.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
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

    /** Episode facts when this title is a series and we have them. */
    val show: StateFlow<ShowInfo?> =
        repository.observeShows()
            .map { shows -> if (key.mediaType == MediaType.TV) shows[key.tmdbId] else null }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Where to watch this title here, or null until it has been looked up. */
    val availability: StateFlow<WatchAvailability?> =
        repository.observeAvailability()
            .map { it[key] }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val checking = MutableStateFlow(true)
    /** True while the first lookup is running, to tell "still checking" from "could not check". */
    val checkingAvailability: StateFlow<Boolean> = checking.asStateFlow()

    init {
        viewModelScope.launch {
            repository.refreshAvailability(key)
            checking.value = false
        }
        // Fetch episode facts as soon as a series is (or becomes) one you are watching.
        if (key.mediaType == MediaType.TV) {
            viewModelScope.launch {
                title.map { it?.entry?.status == Status.WATCHING }
                    .distinctUntilChanged()
                    .filter { it }
                    .collect { repository.refreshShow(key.tmdbId) }
            }
        }
    }

    // The personal-layer actions only apply once the title is logged, so they read the entry id
    // off the current state and no-op if it is not in the library.
    private val entryId: Long? get() = title.value?.entry?.entryId

    fun add(status: Status) {
        val movie = title.value?.movie ?: return
        viewModelScope.launch { repository.addToLibrary(movie, status) }
    }

    fun moveStatus(status: Status) {
        val id = entryId ?: return
        viewModelScope.launch { repository.updateStatus(id, status) }
    }

    fun setProgress(progress: Progress) {
        val id = entryId ?: return
        viewModelScope.launch { repository.setProgress(id, progress) }
    }

    fun remove() {
        val id = entryId ?: return
        viewModelScope.launch { repository.removeFromLibrary(id) }
    }
}
