package com.mohdk.watched.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.ui.graphics.vector.ImageVector
import com.mohdk.watched.domain.model.Status

/** How each list is named and drawn, so every screen says the same thing. */
val Status.listName: String
    get() = when (this) {
        Status.WATCHING -> "Watching"
        Status.WATCHLIST -> "Watchlist"
        Status.WATCHED -> "Watched"
    }

/** Wording for the action that puts a title on this list. */
val Status.actionLabel: String
    get() = when (this) {
        Status.WATCHING -> "Mark as watching"
        Status.WATCHLIST -> "Move to Watchlist"
        Status.WATCHED -> "Mark as watched"
    }

val Status.icon: ImageVector
    get() = when (this) {
        Status.WATCHING -> Icons.Filled.PlayCircle
        Status.WATCHLIST -> Icons.Filled.Bookmark
        Status.WATCHED -> Icons.Filled.CheckCircle
    }

/** The three lists in the order the toggles show them. */
val statusOptions: List<Pair<Status, String>> = Status.entries.map { it to it.listName }
