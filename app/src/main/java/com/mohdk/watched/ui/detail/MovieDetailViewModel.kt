package com.mohdk.watched.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.domain.model.UserMovie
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

    private val entryId: Long =
        savedStateHandle.get<Long>(Routes.DETAIL_ARG_ENTRY_ID) ?: -1L

    val entry: StateFlow<UserMovie?> =
        repository.observeEntry(entryId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onRate(rating: Int) {
        viewModelScope.launch { repository.updateRating(entryId, rating) }
    }

    fun onNotesChange(notes: String) {
        viewModelScope.launch { repository.updateNotes(entryId, notes.ifBlank { null }) }
    }
}
