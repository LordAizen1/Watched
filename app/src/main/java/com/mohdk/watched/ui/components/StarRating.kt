package com.mohdk.watched.ui.components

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
