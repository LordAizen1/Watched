package com.mohdk.watched.ui.mymovies

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.ui.components.EmptyState
import com.mohdk.watched.ui.components.MovieListItem

private enum class LibraryTab(val label: String) {
    WATCHED("Watched"),
    WATCHLIST("Watchlist"),
}

@Composable
fun MyMoviesScreen(
    onMovieClick: (Long) -> Unit,
    viewModel: MyMoviesViewModel = hiltViewModel(),
) {
    val watched by viewModel.watched.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "My Movies",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
        )
        TabRow(selectedTabIndex = selectedTab) {
            LibraryTab.entries.forEachIndexed { index, tab ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(tab.label) },
                )
            }
        }
        when (LibraryTab.entries[selectedTab]) {
            LibraryTab.WATCHED -> MovieList(
                items = watched,
                onMovieClick = onMovieClick,
                emptyTitle = "Nothing logged yet",
                emptySubtitle = "Search to add your first watched movie.",
            )
            LibraryTab.WATCHLIST -> MovieList(
                items = watchlist,
                onMovieClick = onMovieClick,
                emptyTitle = "Your watchlist is empty",
                emptySubtitle = "Add movies you want to get to.",
            )
        }
    }
}

@Composable
private fun MovieList(
    items: List<UserMovie>,
    onMovieClick: (Long) -> Unit,
    emptyTitle: String,
    emptySubtitle: String,
) {
    if (items.isEmpty()) {
        EmptyState(title = emptyTitle, subtitle = emptySubtitle)
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(items, key = { it.entryId }) { item ->
            MovieListItem(
                item = item,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onMovieClick(item.entryId) },
            )
        }
    }
}
