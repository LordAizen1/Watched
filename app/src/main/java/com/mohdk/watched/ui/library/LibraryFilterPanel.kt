package com.mohdk.watched.ui.library

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.languageName
import com.mohdk.watched.ui.components.GenreChip
import com.mohdk.watched.ui.components.ProviderChip

/**
 * Panel holding every list control in one place: media type, sort (with direction), streaming
 * service, genres (pick several), language and decade. Changes apply to the grid straight away, so the main button is just "show
 * the results" with a live count.
 *
 * This is a plain panel the screen slides in over the list, not a Material bottom sheet. A bottom
 * sheet is draggable, so swiping down at the top of its scrolling content fought the scroll and
 * made it flicker. This one only scrolls; it closes from the X, the button, the dim area or Back.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryFilterPanel(
    ui: LibraryUiState,
    maxHeight: Dp,
    onClose: () -> Unit,
    onType: (MediaType?) -> Unit,
    onToggleGenre: (String) -> Unit,
    onDecade: (Int?) -> Unit,
    onLanguage: (String?) -> Unit,
    onToggleProvider: (Int) -> Unit,
    onSort: (SortOrder) -> Unit,
    onAscending: (Boolean) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        // Swallow taps so they do not fall through to the dim area behind and close the panel.
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight)
            .pointerInput(Unit) { detectTapGestures { } },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Filters",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close filters",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                PanelSection("Type") {
                    ChipFlow {
                        GenreChip("All", ui.filter.type == null, { onType(null) })
                        GenreChip("Movies", ui.filter.type == MediaType.MOVIE, { onType(MediaType.MOVIE) })
                        GenreChip("Series", ui.filter.type == MediaType.TV, { onType(MediaType.TV) })
                    }
                }

                PanelSection("Sort by") {
                    ChipFlow {
                        sortOptionsFor(ui.tab).forEach { order ->
                            GenreChip(order.label, ui.sort == order, { onSort(order) })
                        }
                    }
                    ChipFlow {
                        GenreChip(
                            label = ui.sort.directionLabel(ascending = false),
                            selected = !ui.ascending,
                            onClick = { onAscending(false) },
                        )
                        GenreChip(
                            label = ui.sort.directionLabel(ascending = true),
                            selected = ui.ascending,
                            onClick = { onAscending(true) },
                        )
                    }
                }

                if (ui.availableProviders.isNotEmpty()) {
                    PanelSection("Streaming on") {
                        ChipFlow {
                            ui.availableProviders.forEach { provider ->
                                ProviderChip(
                                    provider = provider,
                                    selected = provider.id in ui.filter.providers,
                                    onClick = { onToggleProvider(provider.id) },
                                )
                            }
                        }
                        Text(
                            text = "Included with the service or free. Data from JustWatch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (ui.availableGenres.isNotEmpty()) {
                    PanelSection("Genres") {
                        ChipFlow {
                            ui.availableGenres.forEach { genre ->
                                GenreChip(genre, genre in ui.filter.genres, { onToggleGenre(genre) })
                            }
                        }
                    }
                }

                if (ui.availableLanguages.isNotEmpty()) {
                    PanelSection("Language") {
                        ChipFlow {
                            GenreChip("Any", ui.filter.language == null, { onLanguage(null) })
                            ui.availableLanguages.forEach { code ->
                                GenreChip(languageName(code) ?: code, ui.filter.language == code, { onLanguage(code) })
                            }
                        }
                    }
                }

                if (ui.availableDecades.isNotEmpty()) {
                    PanelSection("Decade") {
                        ChipFlow {
                            GenreChip("Any", ui.filter.decade == null, { onDecade(null) })
                            ui.availableDecades.forEach { decade ->
                                GenreChip("${decade}s", ui.filter.decade == decade, { onDecade(decade) })
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onClear, enabled = ui.filter.isActive) {
                    Text("Clear all")
                }
                Button(onClick = onClose, modifier = Modifier.weight(1f)) {
                    val count = ui.grid.size
                    Text(if (count == 1) "Show 1 title" else "Show $count titles")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun PanelSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}
