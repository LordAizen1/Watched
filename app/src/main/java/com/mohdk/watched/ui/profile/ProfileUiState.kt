package com.mohdk.watched.ui.profile

import com.mohdk.watched.domain.model.Profile

data class ProfileUiState(
    val profile: Profile = Profile("Guest", null),
    val watchedCount: Int = 0,
    val watchlistCount: Int = 0,
    val thisYearCount: Int = 0,
    // True while a backup is being written or read.
    val backupBusy: Boolean = false,
    // Outcome of the last export or import.
    val backupMessage: String? = null,
)
