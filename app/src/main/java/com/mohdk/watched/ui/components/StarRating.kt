package com.mohdk.watched.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Five-star row for a 1..10 internal rating (each half-star is 1 unit, so 9 -> 4.5 stars).
 * Half and partial fills are drawn by overlaying a purple star clipped to a fraction width
 * over a faint background star, so it needs only the core Star icon (no extended icons).
 */
@Composable
fun StarRating(
    rating: Int?,
    modifier: Modifier = Modifier,
    starSize: Dp = 14.dp,
    maxStars: Int = 5,
) {
    val stars = (rating ?: 0) / 2.0
    Row(modifier = modifier) {
        for (i in 1..maxStars) {
            val fill = (stars - (i - 1)).coerceIn(0.0, 1.0).toFloat()
            StarUnit(fill = fill, size = starSize)
        }
    }
}

/**
 * Tappable five-star rating for the detail screen. Tapping the left half of a star sets a
 * half (e.g. 3.5 -> 7), the right half sets a whole (4 -> 8). Stores on the 1..10 scale.
 */
@Composable
fun RatingInput(
    rating: Int?,
    onRate: (Int) -> Unit,
    modifier: Modifier = Modifier,
    starSize: Dp = 34.dp,
    gap: Dp = 6.dp,
    maxStars: Int = 5,
) {
    val density = LocalDensity.current
    val stars = (rating ?: 0) / 2.0
    Row(
        modifier = modifier.pointerInput(maxStars, starSize, gap) {
            detectTapGestures { offset ->
                val starPx = with(density) { starSize.toPx() }
                val gapPx = with(density) { gap.toPx() }
                val unit = starPx + gapPx
                val index = (offset.x / unit).toInt().coerceIn(0, maxStars - 1)
                val withinStar = offset.x - index * unit
                val half = withinStar < starPx / 2f
                onRate(index * 2 + if (half) 1 else 2)
            }
        },
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (i in 1..maxStars) {
            val fill = (stars - (i - 1)).coerceIn(0.0, 1.0).toFloat()
            StarUnit(fill = fill, size = starSize)
        }
    }
}

@Composable
private fun StarUnit(fill: Float, size: Dp) {
    Box(modifier = Modifier.size(size)) {
        // Faint full star underneath.
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
            modifier = Modifier.size(size),
        )
        // Purple star on top, full size, but only its left [fill] fraction is drawn so a
        // half rating shows a star filled halfway across (not a shrunken star).
        if (fill > 0f) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(size)
                    .drawWithContent {
                        clipRect(right = this.size.width * fill) {
                            this@drawWithContent.drawContent()
                        }
                    },
            )
        }
    }
}
