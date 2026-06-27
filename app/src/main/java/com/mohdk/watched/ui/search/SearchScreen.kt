package com.mohdk.watched.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.ui.components.EmptyState
import com.mohdk.watched.ui.components.MoviePoster
import com.mohdk.watched.ui.components.SearchField

@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val query by viewModel.queryText.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val statuses by viewModel.libraryStatuses.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        SearchField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            onClear = { viewModel.onQueryChange("") },
            placeholder = "Search movies",
            autoFocus = true,
        )
        Box(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
            when (val s = state) {
                SearchUiState.Idle -> EmptyState(
                    title = "Find a movie",
                    subtitle = "Search TMDB by title to see results here.",
                )
                SearchUiState.Loading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.primary,
                )
                SearchUiState.NoResults -> EmptyState(
                    title = "No matches",
                    subtitle = "Nothing found for \"$query\". Try another title.",
                )
                is SearchUiState.Error -> EmptyState(
                    title = "Could not search",
                    subtitle = s.message,
                )
                is SearchUiState.Results -> SearchResults(
                    movies = s.movies,
                    statuses = statuses,
                    onAdd = viewModel::add,
                    header = if (query.isBlank()) "Popular right now" else null,
                )
            }
        }
    }
}

@Composable
private fun SearchResults(
    movies: List<Movie>,
    statuses: Map<Int, Status>,
    onAdd: (Movie, Status) -> Unit,
    header: String? = null,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (header != null) {
            item {
                Text(
                    text = header,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        items(movies, key = { it.tmdbId }) { movie ->
            SearchResultRow(
                movie = movie,
                status = statuses[movie.tmdbId],
                onAdd = { onAdd(movie, it) },
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    movie: Movie,
    status: Status?,
    onAdd: (Status) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MoviePoster(
            posterPath = movie.posterPath,
            title = movie.title,
            size = "w185",
            modifier = Modifier
                .width(46.dp)
                .height(69.dp)
                .clip(RoundedCornerShape(6.dp)),
        )
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = movie.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                movie.year?.toString(),
                movie.genres.take(2).joinToString(", ").ifEmpty { null },
            ).joinToString("  ·  ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AddButton(
            active = status == Status.WATCHLIST,
            activeIcon = Icons.Filled.Bookmark,
            inactiveIcon = Icons.Outlined.BookmarkBorder,
            contentDescription = "Add to watchlist",
            onClick = { onAdd(Status.WATCHLIST) },
        )
        AddButton(
            active = status == Status.WATCHED,
            activeIcon = Icons.Filled.CheckCircle,
            inactiveIcon = Icons.Outlined.CheckCircle,
            contentDescription = "Mark as watched",
            onClick = { onAdd(Status.WATCHED) },
        )
    }
}

@Composable
private fun AddButton(
    active: Boolean,
    activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    inactiveIcon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = if (active) activeIcon else inactiveIcon,
            contentDescription = contentDescription,
            tint = if (active) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
