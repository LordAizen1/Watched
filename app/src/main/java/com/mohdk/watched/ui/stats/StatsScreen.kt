package com.mohdk.watched.ui.stats

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohdk.watched.ui.components.EmptyState

/**
 * Phase 1 placeholder. Phase 5 builds the showcase stats (charts + totals) here.
 */
@Composable
fun StatsScreen() {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Stats",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp),
        )
        EmptyState(
            title = "Your movie patterns",
            subtitle = "Charts and totals arrive in Phase 5.",
        )
    }
}
