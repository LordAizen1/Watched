package com.mohdk.watched.domain.model

/** A streaming service or store, as TMDB (via JustWatch) lists it. */
data class WatchProvider(
    val id: Int,
    val name: String,
    val logoPath: String?,
)

/**
 * Where one title can be watched in one country. [stream] is included with a subscription,
 * [free] costs nothing (often with ads), [rent] and [buy] are paid per title. [link] is TMDB's
 * web page listing every option.
 */
data class WatchAvailability(
    // ISO 3166 country code the lists apply to, e.g. "IN".
    val region: String,
    val stream: List<WatchProvider> = emptyList(),
    val free: List<WatchProvider> = emptyList(),
    val rent: List<WatchProvider> = emptyList(),
    val buy: List<WatchProvider> = emptyList(),
    val link: String? = null,
) {
    val isEmpty: Boolean get() = stream.isEmpty() && free.isEmpty() && rent.isEmpty() && buy.isEmpty()

    /** Services you can watch it on without paying for this title: what the filter works on. */
    val included: List<WatchProvider> get() = (stream + free).distinctBy { it.id }
}
