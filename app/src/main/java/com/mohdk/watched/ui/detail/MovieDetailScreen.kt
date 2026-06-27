package com.mohdk.watched.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.TitleDetail
import com.mohdk.watched.ui.components.MoviePoster
import com.mohdk.watched.ui.components.RatingInput
import com.mohdk.watched.ui.components.formatRating
import com.mohdk.watched.ui.theme.InstrumentSerif
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailScreen(
    onBack: () -> Unit,
    viewModel: MovieDetailViewModel = hiltViewModel(),
) {
    val detail by viewModel.title.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    var showRemoveConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = detail?.movie?.title ?: "Details",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                // The outer nav Scaffold already insets below the status bar, so don't add
                // it again here (that double inset was the extra space above the title).
                windowInsets = WindowInsets(0),
            )
        },
    ) { innerPadding ->
        val current = detail
        if (current == null) {
            // Brief: a browsed title's facts are cached on tap, then this flow emits.
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            DetailContent(
                detail = current,
                onRate = viewModel::onRate,
                onNotesChange = viewModel::onNotesChange,
                onMoveStatus = viewModel::moveStatus,
                onRemove = { showRemoveConfirm = true },
                onAdd = viewModel::add,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    // Edge-to-edge means the window does not resize for the keyboard, so
                    // inset the scroll area by the IME height; the focused notes field then
                    // scrolls into view above the keyboard.
                    .imePadding()
                    // Tap anywhere outside the notes box to dismiss the keyboard.
                    .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }

    if (showRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text("Remove from library?") },
            text = { Text("\"${detail?.movie?.title ?: "This title"}\" will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.remove()
                    showRemoveConfirm = false
                    onBack()
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun DetailContent(
    detail: TitleDetail,
    onRate: (Int) -> Unit,
    onNotesChange: (String) -> Unit,
    onMoveStatus: (Status) -> Unit,
    onRemove: () -> Unit,
    onAdd: (Status) -> Unit,
    modifier: Modifier = Modifier,
) {
    val movie = detail.movie
    val entry = detail.entry
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // Poster + title block (title repeated here, below the app-bar header).
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MoviePoster(
                posterPath = movie.posterPath,
                title = movie.title,
                modifier = Modifier
                    .width(108.dp)
                    .height(162.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val label = when (entry?.status) {
                    Status.WATCHED -> "WATCHED"
                    Status.WATCHLIST -> "WATCHLIST"
                    null -> "NOT IN LIBRARY"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (entry == null) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = InstrumentSerif,
                        fontStyle = FontStyle.Italic,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val typeLabel = if (movie.mediaType == MediaType.TV) "Series" else "Movie"
                val sub = listOfNotNull(typeLabel, movie.year?.toString()).joinToString("  ·  ")
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (movie.genres.isNotEmpty()) {
                    Text(
                        text = movie.genres.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                entry?.watchedDate?.let {
                    Text(
                        text = "Watched ${it.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        movie.synopsis?.let {
            Section(title = "Overview") {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        if (entry == null) {
            // Not logged yet: let the user decide and add it from here.
            Section(title = "Add to your library") {
                Button(
                    onClick = { onAdd(Status.WATCHLIST) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Bookmark, contentDescription = null)
                    Text("  Add to Watchlist")
                }
                OutlinedButton(
                    onClick = { onAdd(Status.WATCHED) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Text("  Mark as watched")
                }
            }
        } else {
            Section(title = "Your rating") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingInput(rating = entry.rating, onRate = onRate)
                    formatRating(entry.rating)?.let {
                        Text(
                            text = "  $it / 5",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            Section(title = "Notes") {
                NotesField(
                    entryId = entry.entryId,
                    initial = entry.notes.orEmpty(),
                    onNotesChange = onNotesChange,
                )
            }

            Section(title = "Manage") {
                val target = if (entry.status == Status.WATCHED) Status.WATCHLIST else Status.WATCHED
                val moveLabel = if (target == Status.WATCHLIST) "Move to Watchlist" else "Mark as watched"
                OutlinedButton(
                    onClick = { onMoveStatus(target) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(moveLabel) }
                OutlinedButton(
                    onClick = onRemove,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Remove from library") }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        content()
    }
}

@Composable
private fun NotesField(
    entryId: Long,
    initial: String,
    onNotesChange: (String) -> Unit,
) {
    // Keyed on the entry so it loads the saved note once, then stays user-driven.
    var notes by remember(entryId) { mutableStateOf(initial) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            if (notes.isEmpty()) {
                Text(
                    text = "Add a note about this title",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = notes,
                onValueChange = {
                    notes = it
                    onNotesChange(it)
                },
                textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onBackground),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp),
            )
        }
    }
}
