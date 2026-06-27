package com.mohdk.watched.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.mohdk.watched.domain.model.MediaKey

/** All navigation routes in the app. */
object Routes {
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val STATS = "stats"
    const val PROFILE = "profile"
    const val DETAIL = "detail"
    // Keyed by title (mediaType + tmdbId), not entry id, so a not-yet-logged search result and a
    // logged library item open the same screen.
    const val DETAIL_ARG_TMDB_ID = "tmdbId"
    const val DETAIL_ARG_MEDIA_TYPE = "mediaType"
    const val DETAIL_PATTERN = "$DETAIL/{$DETAIL_ARG_MEDIA_TYPE}/{$DETAIL_ARG_TMDB_ID}"

    fun detail(key: MediaKey) = "$DETAIL/${key.mediaType.name}/${key.tmdbId}"
}

/** The three top-level destinations shown in the bottom navigation bar. */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    SEARCH(Routes.SEARCH, "Search", Icons.Filled.Search),
    LIBRARY(Routes.LIBRARY, "Library", Icons.Filled.Favorite),
    STATS(Routes.STATS, "Stats", Icons.Filled.Star),
}
