package com.mohdk.watched.ui.search

import com.mohdk.watched.domain.model.Movie

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Results(val movies: List<Movie>) : SearchUiState
    data object NoResults : SearchUiState
    data class Error(val message: String) : SearchUiState
}
