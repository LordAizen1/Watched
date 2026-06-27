package com.mohdk.watched.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.mohdk.watched.data.remote.TmdbImage

/**
 * Poster image with a graceful fallback. Loads the TMDB poster via Coil when a path is
 * present, otherwise shows a tinted box with the title's first letter (used for fake
 * data and movies that have no artwork).
 */
@Composable
fun MoviePoster(
    posterPath: String?,
    title: String,
    modifier: Modifier = Modifier,
    size: String = "w500",
) {
    val url = TmdbImage.posterUrl(posterPath, size)
    if (url == null) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title.take(1).uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    } else {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
            // Track Coil's load state so we can shimmer until the poster paints. remember(url)
            // resets it when a recycled grid cell rebinds to a different title.
            var loading by remember(url) { mutableStateOf(true) }
            AsyncImage(
                model = url,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                onState = { state ->
                    loading = state is AsyncImagePainter.State.Loading ||
                        state is AsyncImagePainter.State.Empty
                },
                modifier = Modifier.matchParentSize(),
            )
            if (loading) {
                // The caller already clips the outer box, so the sheen fills it squarely.
                Box(modifier = Modifier.matchParentSize().shimmer(RectangleShape))
            }
        }
    }
}
