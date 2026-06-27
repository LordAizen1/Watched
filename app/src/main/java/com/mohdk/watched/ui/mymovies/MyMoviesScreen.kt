package com.mohdk.watched.ui.mymovies

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.ui.components.EmphasisText
import com.mohdk.watched.ui.components.EmptyState
import com.mohdk.watched.ui.components.FeaturedMovieCard
import com.mohdk.watched.ui.components.GenreChip
import com.mohdk.watched.ui.components.PageDots
import com.mohdk.watched.ui.components.PosterCard
import com.mohdk.watched.ui.components.SearchField
import kotlinx.coroutines.delay

private const val AUTO_SLIDE_MS = 4_000L

@Composable
fun MyMoviesScreen(
    onMovieClick: (Long) -> Unit,
    viewModel: MyMoviesViewModel = hiltViewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HomeHeader()
                // Local filter over the movies already on device (TMDB search is its own tab).
                SearchField(
                    value = ui.query,
                    onValueChange = viewModel::onQueryChange,
                    onClear = { viewModel.onQueryChange("") },
                    placeholder = "Search your movies",
                )
                LibraryToggle(selected = ui.tab, onSelect = viewModel::selectTab)
                // While searching, collapse the home sections down to just the results.
                if (!ui.isSearching) {
                    if (ui.featured.isNotEmpty()) {
                        FeaturedCarousel(items = ui.featured, onMovieClick = onMovieClick)
                    }
                    if (ui.genres.isNotEmpty()) {
                        GenreChipRow(
                            genres = ui.genres,
                            selected = ui.selectedGenre,
                            onSelect = viewModel::selectGenre,
                        )
                    }
                    if (ui.grid.isNotEmpty()) {
                        SortRow(current = ui.sort, onSelect = viewModel::setSort)
                    }
                }
            }
        }

        if (ui.grid.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val watched = ui.tab == Status.WATCHED
                EmptyState(
                    title = when {
                        ui.isSearching -> "No matches"
                        watched -> "Nothing logged yet"
                        else -> "Your watchlist is empty"
                    },
                    subtitle = when {
                        ui.isSearching -> "No movies here match \"${ui.query}\"."
                        watched -> "Search to add your first watched movie."
                        else -> "Add movies you want to get to."
                    },
                )
            }
        } else {
            items(ui.grid, key = { it.entryId }) { movie ->
                PosterCard(item = movie, onClick = { onMovieClick(movie.entryId) })
            }
        }
    }
}

@Composable
private fun HomeHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "W",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Column {
            Text(
                text = "Welcome back",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            EmphasisText(
                text = "My Movies",
                emphasize = "Movies",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun LibraryToggle(
    selected: Status,
    onSelect: (Status) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ToggleSegment("Watched", selected == Status.WATCHED) { onSelect(Status.WATCHED) }
        ToggleSegment("Watchlist", selected == Status.WATCHLIST) { onSelect(Status.WATCHLIST) }
    }
}

@Composable
private fun RowScope.ToggleSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FeaturedCarousel(
    items: List<UserMovie>,
    onMovieClick: (Long) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })

    // Auto-advance through the top 5, wrapping back to the first. Skip a tick while the
    // user is dragging so the auto-slide does not fight a manual swipe.
    LaunchedEffect(pagerState, items.size) {
        if (items.size <= 1) return@LaunchedEffect
        while (true) {
            delay(AUTO_SLIDE_MS)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % items.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
        ) { page ->
            val movie = items[page]
            FeaturedMovieCard(item = movie, onClick = { onMovieClick(movie.entryId) })
        }
        if (items.size > 1) {
            PageDots(
                count = items.size,
                selected = pagerState.currentPage,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun GenreChipRow(
    genres: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            GenreChip(label = "All", selected = selected == null, onClick = { onSelect(null) })
        }
        items(genres) { genre ->
            GenreChip(label = genre, selected = selected == genre, onClick = { onSelect(genre) })
        }
    }
}

@Composable
private fun SortRow(
    current: SortOrder,
    onSelect: (SortOrder) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Sorted by ${current.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                SortOrder.entries.forEach { order ->
                    DropdownMenuItem(
                        text = { Text(order.label) },
                        onClick = {
                            onSelect(order)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
