package com.mohdk.watched.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.UserMovie

/** Series progress drawn on a card. [fraction] is null when episode counts are unknown. */
data class PosterProgress(
    val label: String,
    val fraction: Float?,
)

/**
 * Grid item: rounded poster (2:3) + title + year. Tap opens the detail; long-press
 * reports the poster's on-screen bounds so the screen can show a context menu over it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PosterCard(
    item: UserMovie,
    onClick: () -> Unit,
    onLongPress: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    progress: PosterProgress? = null,
) {
    var posterBounds by remember { mutableStateOf(Rect.Zero) }

    Column(
        modifier = modifier.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
            onLongClick = { onLongPress(posterBounds) },
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                // Use the position + full size, not boundsInWindow(), so a card that the grid
                // clips at the nav bar still reports its real (unclipped) poster size.
                .onGloballyPositioned {
                    posterBounds = Rect(
                        it.positionInWindow(),
                        Size(it.size.width.toFloat(), it.size.height.toFloat()),
                    )
                },
        ) {
            MoviePoster(
                posterPath = item.movie.posterPath,
                title = item.movie.title,
                modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
            )
            Text(
                text = if (item.movie.mediaType == MediaType.TV) "TV" else "MOVIE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            progress?.fraction?.let { fraction ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(Color.Black.copy(alpha = 0.6f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
        Text(
            text = item.movie.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        // A blank fallback keeps every card the same height in the grid.
        Text(
            text = progress?.label ?: item.movie.year?.toString() ?: " ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 1.dp),
        )
    }
}
