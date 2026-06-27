package com.mohdk.watched.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

/** All navigation routes in the app. */
object Routes {
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val STATS = "stats"
    const val PROFILE = "profile"
    const val DETAIL = "detail"
    const val DETAIL_ARG_ENTRY_ID = "entryId"
    const val DETAIL_PATTERN = "$DETAIL/{$DETAIL_ARG_ENTRY_ID}"

    fun detail(entryId: Long) = "$DETAIL/$entryId"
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
