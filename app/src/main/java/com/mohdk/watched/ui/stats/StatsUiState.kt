package com.mohdk.watched.ui.stats

import com.mohdk.watched.domain.stats.Stats

/**
 * Stats screen state. [isLoading] is true only for the initial value, before the Room flows emit,
 * so the screen can stay blank for a beat instead of flashing the empty state.
 */
data class StatsUiState(
    val stats: Stats = Stats.EMPTY,
    val isLoading: Boolean = true,
)
