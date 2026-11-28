package com.mohdk.watched.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.ui.components.EmptyState
import com.mohdk.watched.ui.components.MoviePoster
import com.mohdk.watched.ui.components.SearchField
import com.mohdk.watched.ui.components.SearchResultRowSkeleton
import com.mohdk.watched.ui.components.SegmentedToggle

@Composable
fun SearchScreen(
    onMovieClick: (MediaKey) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val onOpen: (Movie) -> Unit = { movie ->
        viewModel.onOpen(movie)
        onMovieClick(movie.key)
    }
    val query by viewModel.queryText.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val statuses by viewModel.libraryStatuses.collectAsStateWithLifecycle()
    val mediaType by viewModel.selectedMediaType.collectAsStateWithLifecycle()
    val isTv = mediaType == MediaType.TV
    val noun = if (isTv) "shows" else "movies"

    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    // Hide the keyboard once the user starts scrolling the results.
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) focusManager.clearFocus()
    }

    // Keep the last results on screen while a new type/query loads, so toggling does not
    // flash a spinner (the content swap mid-animation is what made the toggle stutter).
    var lastResults by remember { mutableStateOf<List<Movie>>(emptyList()) }
    (state as? SearchUiState.Results)?.let { lastResults = it.movies }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // Tap anywhere outside the field to dismiss the keyboard.
            .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
            .padding(16.dp),
    ) {
        SearchField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            onClear = { viewModel.onQueryChange("") },
            placeholder = "Search $noun",
            autoFocus = true,
        )
        SegmentedToggle(
            options = listOf(MediaType.MOVIE to "Movies", MediaType.TV to "Shows"),
            selected = mediaType,
            onSelect = viewModel::onMediaTypeChange,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
        // weight(1f), not fillMaxSize(): in a Column, fillMaxSize makes this Box demand the whole
        // height and overflow past the bottom padding, so the results ran under the nav bar. weight
        // takes only the leftover space, keeping the same bottom gap the Library grid has.
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp)) {
            when (val s = state) {
                SearchUiState.Idle -> EmptyState(
                    title = "Find something",
                    subtitle = "Search TMDB by title to see results here.",
                )
                SearchUiState.Loading -> if (lastResults.isEmpty()) {
                    SearchResultsSkeleton()
                } else {
                    SearchResults(
                        movies = lastResults,
                        statuses = statuses,
                        onAdd = viewModel::add,
                        onOpen = onOpen,
                        header = if (query.isBlank()) "Popular $noun" else null,
                        listState = listState,
                    )
                }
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
                    onOpen = onOpen,
                    header = if (query.isBlank()) "Popular $noun" else null,
                    listState = listState,
                )
            }
        }
    }
}

@Composable
private fun SearchResults(
    movies: List<Movie>,
    statuses: Map<MediaKey, Status>,
    onAdd: (Movie, Status) -> Unit,
    onOpen: (Movie) -> Unit,
    listState: LazyListState,
    header: String? = null,
) {
    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
        items(movies, key = { "${it.mediaType}_${it.tmdbId}" }) { movie ->
            SearchResultRow(
                movie = movie,
                status = statuses[movie.key],
                onAdd = { onAdd(movie, it) },
                onOpen = { onOpen(movie) },
            )
        }
    }
}

@Composable
private fun SearchResultsSkeleton() {
    // Stand-in rows while the first page loads, so the list keeps its shape instead of a spinner.
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(SKELETON_ROWS) {
            SearchResultRowSkeleton()
        }
    }
}

private const val SKELETON_ROWS = 8

@Composable
private fun SearchResultRow(
    movie: Movie,
    status: Status?,
    onAdd: (Status) -> Unit,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 8.dp),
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
            active = status == Status.WATCHING,
            activeIcon = Icons.Filled.PlayCircle,
            inactiveIcon = Icons.Outlined.PlayCircle,
            contentDescription = "Mark as watching",
            onClick = { onAdd(Status.WATCHING) },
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
