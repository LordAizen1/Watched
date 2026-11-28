package com.mohdk.watched.domain.providers

import com.mohdk.watched.domain.model.WatchProvider

// Endings TMDB adds for another way of getting the same service.
private val VARIANT_SUFFIXES = listOf(
    "standard with ads",
    "basic with ads",
    "with ads",
    "amazon channel",
    "apple tv channel",
)

/**
 * Drop repeat listings such as "Netflix Standard with Ads" next to "Netflix". A variant is only
 * removed when the plain service is in the same list, so a title that is solely on, say,
 * "Crunchyroll Amazon Channel" still shows it.
 */
fun dropProviderVariants(providers: List<WatchProvider>): List<WatchProvider> {
    val names = providers.map { it.name.trim().lowercase() }.toSet()
    return providers.filterNot { provider ->
        val name = provider.name.trim().lowercase()
        VARIANT_SUFFIXES.any { suffix ->
            name.endsWith(" $suffix") && name.removeSuffix(" $suffix") in names
        }
    }
}
