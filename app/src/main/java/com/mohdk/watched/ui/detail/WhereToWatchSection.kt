package com.mohdk.watched.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohdk.watched.domain.model.WatchAvailability
import com.mohdk.watched.domain.model.WatchProvider
import com.mohdk.watched.ui.components.ProviderTile
import java.util.Locale

/**
 * The services carrying a title in the user's country, grouped by how you get it. TMDB requires
 * JustWatch to be credited wherever this data is shown.
 */
@Composable
fun WhereToWatchSection(
    availability: WatchAvailability?,
    checking: Boolean,
) {
    val uriHandler = LocalUriHandler.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val country = availability?.region?.let(::countryName)
        Text(
            text = if (country != null) "Where to watch in $country" else "Where to watch",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        when {
            availability == null -> Note(
                if (checking) "Checking..." else "Connect to the internet to see where to watch this.",
            )
            availability.isEmpty -> Note("Not listed on any service here right now.")
            else -> {
                ProviderGroup("Stream", availability.stream)
                ProviderGroup("Free", availability.free)
                ProviderGroup("Rent", availability.rent)
                ProviderGroup("Buy", availability.buy)
            }
        }

        if (availability != null) {
            availability.link?.takeUnless { availability.isEmpty }?.let { link ->
                TextButton(onClick = { runCatching { uriHandler.openUri(link) } }) {
                    Text("See all options on TMDB")
                }
            }
            Note("Streaming data from JustWatch.")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderGroup(label: String, providers: List<WatchProvider>) {
    if (providers.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            providers.forEach { ProviderTile(it) }
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun countryName(code: String): String =
    Locale.forLanguageTag("und-$code").getDisplayCountry(Locale.ENGLISH).ifBlank { code }
