package com.mohdk.watched.ui.library

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.Profile
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.ui.components.EmphasisText
import com.mohdk.watched.ui.components.EmptyState
import com.mohdk.watched.ui.components.FeaturedMovieCard
import com.mohdk.watched.ui.components.GenreChip
import com.mohdk.watched.ui.components.PageDots
import com.mohdk.watched.ui.components.PosterCard
import com.mohdk.watched.ui.components.PosterCardSkeleton
import com.mohdk.watched.ui.components.ProfileAvatar
import com.mohdk.watched.ui.components.SearchField
import com.mohdk.watched.ui.components.SegmentedToggle
import kotlinx.coroutines.delay

private const val AUTO_SLIDE_MS = 5_000L
private const val LIBRARY_SKELETON_COUNT = 6

@Composable
fun LibraryScreen(
    onMovieClick: (MediaKey) -> Unit,
    onProfileClick: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()

    val focusManager = LocalFocusManager.current
    val gridState = rememberLazyGridState()
    // Hide the keyboard once the user starts scrolling the grid.
    LaunchedEffect(gridState.isScrollInProgress) {
        if (gridState.isScrollInProgress) focusManager.clearFocus()
    }

    var pendingRemove by remember { mutableStateOf<UserMovie?>(null) }
    var contextTarget by remember { mutableStateOf<Pair<UserMovie, Rect>?>(null) }
    val gridBlur by animateDpAsState(
        targetValue = if (contextTarget != null) 18.dp else 0.dp,
        label = "gridBlur",
    )

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .blur(gridBlur)
            // Tap anywhere outside the field to dismiss the keyboard.
            .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) },
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HomeHeader(profile = ui.profile, onProfileClick = onProfileClick)
                // Local filter over the movies already on device (TMDB search is its own tab).
                SearchField(
                    value = ui.query,
                    onValueChange = viewModel::onQueryChange,
                    onClear = { viewModel.onQueryChange("") },
                    placeholder = "Search your library",
                )
                SegmentedToggle(
                    options = listOf(
                        Status.WATCHED to "Watched",
                        Status.WATCHLIST to "Watchlist",
                    ),
                    selected = ui.tab,
                    onSelect = viewModel::selectTab,
                    modifier = Modifier.fillMaxWidth(),
                )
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

        if (ui.isLoading) {
            // Cold open, before Room emits: tile a few skeleton cards under the header.
            items(LIBRARY_SKELETON_COUNT) {
                PosterCardSkeleton()
            }
        } else if (ui.grid.isEmpty()) {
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
                PosterCard(
                    item = movie,
                    onClick = { onMovieClick(movie.movie.key) },
                    onLongPress = { rect -> contextTarget = movie to rect },
                )
            }
        }
    }

    contextTarget?.let { (movie, rect) ->
        LibraryItemContextMenu(
            item = movie,
            bounds = rect,
            onMove = { status ->
                viewModel.moveStatus(movie.entryId, status)
                contextTarget = null
            },
            onRemove = {
                pendingRemove = movie
                contextTarget = null
            },
            onDismiss = { contextTarget = null },
        )
    }

    pendingRemove?.let { movie ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("Remove from library?") },
            text = { Text("\"${movie.movie.title}\" will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeEntry(movie.entryId)
                    pendingRemove = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun HomeHeader(
    profile: Profile,
    onProfileClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Welcome back",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            EmphasisText(
                text = profile.displayName,
                emphasize = profile.displayName,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        ProfileAvatar(
            avatarPath = profile.avatarPath,
            name = profile.displayName,
            modifier = Modifier.size(44.dp),
            onClick = onProfileClick,
        )
    }
}

@Composable
private fun FeaturedCarousel(
    items: List<UserMovie>,
    onMovieClick: (MediaKey) -> Unit,
) {
    val count = items.size
    // A large virtual page count so auto-advance always steps forward by one and never rewinds
    // through every card when looping. Start in the middle so swiping works both ways.
    val loopCount = if (count <= 1) count else count * 1000
    val startPage = if (count <= 1) 0 else loopCount / 2 - (loopCount / 2) % count
    // Key on the count so each tab (and any change in card count) gets a fresh pager centered in
    // its own range. Without this the two tabs share one state and a stale page from the larger
    // list clamps the smaller list to its last card, which stops the loop.
    val pagerState = key(count) {
        rememberPagerState(initialPage = startPage, pageCount = { loopCount })
    }

    // Auto-advance one page. Skip a tick while the user is dragging so it does not fight a swipe.
    LaunchedEffect(pagerState, count) {
        if (count <= 1) return@LaunchedEffect
        while (true) {
            delay(AUTO_SLIDE_MS)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(
                    pagerState.currentPage + 1,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
        ) { page ->
            val movie = items[page % count]
            FeaturedMovieCard(item = movie, onClick = { onMovieClick(movie.movie.key) })
        }
        if (count > 1) {
            PageDots(
                count = count,
                selected = pagerState.currentPage % count,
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
