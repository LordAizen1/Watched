package com.mohdk.watched.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.domain.model.MediaKey
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Profile
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.domain.model.WatchProvider
import com.mohdk.watched.domain.model.languageName
import com.mohdk.watched.ui.components.EmphasisText
import com.mohdk.watched.ui.components.EmptyState
import com.mohdk.watched.ui.components.FeaturedMovieCard
import com.mohdk.watched.ui.components.PageDots
import com.mohdk.watched.ui.components.PosterCard
import com.mohdk.watched.ui.components.PosterCardSkeleton
import com.mohdk.watched.ui.components.ProfileAvatar
import com.mohdk.watched.ui.components.ProviderLogo
import com.mohdk.watched.ui.components.SearchField
import com.mohdk.watched.ui.components.SegmentedToggle
import com.mohdk.watched.ui.components.statusOptions
import kotlinx.coroutines.delay

private const val AUTO_SLIDE_MS = 5_000L
private const val LIBRARY_SKELETON_ROWS = 2

// Screens at least this wide (in dp) get three poster columns, narrower ones get two. A Galaxy
// S25 Ultra is about 411dp wide, a small phone about 360dp. Change this to move the cut-off.
private val THREE_COLUMN_MIN_WIDTH = 380.dp

private val ScreenGutter = 16.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    onMovieClick: (MediaKey) -> Unit,
    onProfileClick: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()

    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    // Hide the keyboard once the user starts scrolling the list.
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) focusManager.clearFocus()
    }

    var pendingRemove by remember { mutableStateOf<UserMovie?>(null) }
    var contextTarget by remember { mutableStateOf<Pair<UserMovie, Rect>?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    // Picks up newly aired episodes and service changes when the app comes back to the front.
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    val gridBlur by animateDpAsState(
        targetValue = if (contextTarget != null) 18.dp else 0.dp,
        label = "gridBlur",
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= THREE_COLUMN_MIN_WIDTH) 3 else 2
        val gap = if (columns == 3) 12.dp else 16.dp
        val rows = remember(ui.grid, columns) { ui.grid.chunked(columns) }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .blur(gridBlur)
                // Tap anywhere outside the field to dismiss the keyboard.
                .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) },
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            // The greeting scrolls away; the controls below it stay pinned to the top.
            item(key = "greeting") {
                HomeHeader(
                    profile = ui.profile,
                    onProfileClick = onProfileClick,
                    modifier = Modifier.padding(start = ScreenGutter, end = ScreenGutter, top = 16.dp, bottom = 12.dp),
                )
            }

            stickyHeader(key = "controls") {
                LibraryControls(
                    ui = ui,
                    onQueryChange = viewModel::onQueryChange,
                    onOpenFilters = {
                        focusManager.clearFocus()
                        showFilters = true
                    },
                    onSelectTab = viewModel::selectTab,
                    onSelectSort = viewModel::selectSort,
                    onRemoveType = { viewModel.setType(null) },
                    onRemoveGenre = viewModel::toggleGenre,
                    onRemoveDecade = { viewModel.setDecade(null) },
                    onRemoveLanguage = { viewModel.setLanguage(null) },
                    onRemoveProvider = viewModel::toggleProvider,
                )
            }

            if (ui.showFeatured) {
                item(key = "featured") {
                    Column(
                        modifier = Modifier.padding(start = ScreenGutter, end = ScreenGutter, top = 8.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Recently watched",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        FeaturedCarousel(items = ui.featured, onMovieClick = onMovieClick)
                    }
                }
            }

            if (ui.isLoading) {
                // Cold open, before Room emits: tile a few skeleton cards under the controls.
                items(LIBRARY_SKELETON_ROWS) {
                    PosterRow(columns = columns, gap = gap) {
                        repeat(columns) { PosterCardSkeleton(Modifier.weight(1f)) }
                    }
                }
            } else if (ui.grid.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val narrowed = ui.isSearching || ui.filter.isActive
                        EmptyState(
                            title = when {
                                narrowed -> "No matches"
                                ui.tab == Status.WATCHING -> "Nothing in progress"
                                ui.tab == Status.WATCHED -> "Nothing logged yet"
                                else -> "Your watchlist is empty"
                            },
                            subtitle = when {
                                ui.isSearching -> "No titles here match \"${ui.query.trim()}\"."
                                ui.filter.isActive -> "No titles match these filters."
                                ui.tab == Status.WATCHING -> "Mark a title as watching to track it here."
                                ui.tab == Status.WATCHED -> "Search to add your first watched movie."
                                else -> "Add movies you want to get to."
                            },
                        )
                        if (ui.filter.isActive) {
                            TextButton(onClick = viewModel::clearFilters) { Text("Clear filters") }
                        }
                    }
                }
            } else {
                items(rows, key = { row -> row.first().entryId }) { row ->
                    PosterRow(columns = columns, gap = gap) {
                        row.forEach { movie ->
                            PosterCard(
                                item = movie,
                                onClick = { onMovieClick(movie.movie.key) },
                                onLongPress = { rect -> contextTarget = movie to rect },
                                modifier = Modifier.weight(1f),
                                progress = if (ui.tab == Status.WATCHING) {
                                    posterProgress(movie, ui.shows[movie.movie.tmdbId])
                                } else {
                                    null
                                },
                            )
                        }
                        // Keep a short last row aligned to the same column width.
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Filter panel: dimmed backdrop (tap to close) and the panel sliding up from the bottom.
        AnimatedVisibility(visible = showFilters, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .pointerInput(Unit) { detectTapGestures(onTap = { showFilters = false }) },
            )
        }
        AnimatedVisibility(
            visible = showFilters,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            LibraryFilterPanel(
                ui = ui,
                maxHeight = maxHeight * 0.85f,
                onClose = { showFilters = false },
                onType = viewModel::setType,
                onToggleGenre = viewModel::toggleGenre,
                onDecade = viewModel::setDecade,
                onLanguage = viewModel::setLanguage,
                onToggleProvider = viewModel::toggleProvider,
                onSort = viewModel::selectSort,
                onAscending = viewModel::setAscending,
                onClear = viewModel::clearFilters,
            )
        }
    }

    BackHandler(enabled = showFilters) { showFilters = false }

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

/** One row of poster cards, spaced the same way whether it holds cards, skeletons or a gap. */
@Composable
private fun PosterRow(
    columns: Int,
    gap: Dp,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ScreenGutter, end = ScreenGutter, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

@Composable
private fun HomeHeader(
    profile: Profile,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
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

/**
 * The pinned block: search + filter button, the list switch, and a quick row with the
 * sort and any active filters. The solid background hides the list as it scrolls underneath.
 */
@Composable
private fun LibraryControls(
    ui: LibraryUiState,
    onQueryChange: (String) -> Unit,
    onOpenFilters: () -> Unit,
    onSelectTab: (Status) -> Unit,
    onSelectSort: (SortOrder) -> Unit,
    onRemoveType: () -> Unit,
    onRemoveGenre: (String) -> Unit,
    onRemoveDecade: () -> Unit,
    onRemoveLanguage: () -> Unit,
    onRemoveProvider: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = ScreenGutter, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Local filter over the movies already on device (TMDB search is its own tab).
            SearchField(
                value = ui.query,
                onValueChange = onQueryChange,
                onClear = { onQueryChange("") },
                placeholder = "Search your library",
                modifier = Modifier.weight(1f),
            )
            FilterButton(activeCount = ui.filter.activeCount, onClick = onOpenFilters)
        }

        SegmentedToggle(
            options = statusOptions,
            selected = ui.tab,
            onSelect = onSelectTab,
            modifier = Modifier.fillMaxWidth(),
        )

        if (!ui.isLoading && ui.tabTotal > 0) {
            QuickRow(
                ui = ui,
                onSelectSort = onSelectSort,
                onRemoveType = onRemoveType,
                onRemoveGenre = onRemoveGenre,
                onRemoveDecade = onRemoveDecade,
                onRemoveLanguage = onRemoveLanguage,
                onRemoveProvider = onRemoveProvider,
            )
        }
    }
}

@Composable
private fun FilterButton(activeCount: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val active = activeCount > 0
    Box(modifier = Modifier.size(46.dp)) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            color = if (active) colors.primary else colors.surfaceContainerLow,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Filters",
                    tint = if (active) colors.onPrimary else colors.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (active) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(colors.onBackground),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.background,
                )
            }
        }
    }
}

/** Sort chip, then one removable chip per active filter, and the result count on the right. */
@Composable
private fun QuickRow(
    ui: LibraryUiState,
    onSelectSort: (SortOrder) -> Unit,
    onRemoveType: () -> Unit,
    onRemoveGenre: (String) -> Unit,
    onRemoveDecade: () -> Unit,
    onRemoveLanguage: () -> Unit,
    onRemoveProvider: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item(key = "sort") {
                SortChip(
                    tab = ui.tab,
                    sort = ui.sort,
                    ascending = ui.ascending,
                    onSelect = onSelectSort,
                )
            }
            ui.filter.type?.let { type ->
                item(key = "type") {
                    ActiveFilterChip(
                        label = if (type == MediaType.TV) "Series" else "Movies",
                        onRemove = onRemoveType,
                    )
                }
            }
            items(
                ui.availableProviders.filter { it.id in ui.filter.providers },
                key = { "provider-${it.id}" },
            ) { provider ->
                ActiveFilterChip(
                    label = provider.name,
                    onRemove = { onRemoveProvider(provider.id) },
                    logo = provider,
                )
            }
            items(ui.filter.genres.sorted(), key = { "genre-$it" }) { genre ->
                ActiveFilterChip(label = genre, onRemove = { onRemoveGenre(genre) })
            }
            ui.filter.language?.let { code ->
                item(key = "language") {
                    ActiveFilterChip(label = languageName(code) ?: code, onRemove = onRemoveLanguage)
                }
            }
            ui.filter.decade?.let { decade ->
                item(key = "decade") {
                    ActiveFilterChip(label = "${decade}s", onRemove = onRemoveDecade)
                }
            }
        }
        Text(
            text = ui.grid.size.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 10.dp),
        )
    }
}

@Composable
private fun SortChip(
    tab: Status,
    sort: SortOrder,
    ascending: Boolean,
    onSelect: (SortOrder) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box {
        // Plain clickable, like the filter chips next to it. Surface(onClick) pads itself out to a
        // 48dp touch target, which made this chip's box taller than the others and pushed the
        // filter chips out of line with it.
        Surface(
            modifier = Modifier.clickable { expanded = true },
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceContainerHighest,
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sort.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant,
                )
                Icon(
                    imageVector = if (ascending) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                    contentDescription = sort.directionLabel(ascending),
                    tint = colors.primary,
                    modifier = Modifier.padding(start = 4.dp).size(16.dp),
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            sortOptionsFor(tab).forEach { order ->
                val current = order == sort
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (current) "${order.label}  ·  ${order.directionLabel(ascending)}" else order.label,
                            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    // Tapping the active sort again reverses it.
                    onClick = {
                        onSelect(order)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ActiveFilterChip(label: String, onRemove: () -> Unit, logo: WatchProvider? = null) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.clickable(onClick = onRemove),
        shape = RoundedCornerShape(10.dp),
        color = colors.primary,
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (logo != null) 8.dp else 14.dp,
                end = 8.dp,
                top = 7.dp,
                bottom = 7.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Small enough not to make this chip taller than the ones beside it.
            logo?.let { ProviderLogo(provider = it, size = 18.dp) }
            if (logo != null) Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.onPrimary,
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove $label filter",
                tint = colors.onPrimary,
                modifier = Modifier.padding(start = 4.dp).size(16.dp),
            )
        }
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
    // Key on the count so a change in card count gets a fresh pager centered in its own range.
    // Without this a stale page from a larger list clamps a smaller list to its last card, which
    // stops the loop.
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
