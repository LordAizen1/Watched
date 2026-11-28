package com.mohdk.watched.domain.model

import java.time.LocalDate

/** One season as TMDB lists it. Season 0 is where TMDB puts specials. */
data class Season(
    val number: Int,
    val episodeCount: Int,
    val airDate: LocalDate?,
)

/** A pointer to one episode, with its air date when TMDB knows it. */
data class EpisodeRef(
    val season: Int,
    val episode: Int,
    val airDate: LocalDate?,
)

/** The episode facts about a series that progress tracking needs, cached so it works offline. */
data class ShowInfo(
    val seasons: List<Season>,
    val lastAired: EpisodeRef?,
    val nextToAir: EpisodeRef?,
    // True once TMDB marks the show as ended or cancelled.
    val ended: Boolean,
)

/**
 * Where the user is in a series: the last episode they finished. Episode 0 of the first season
 * means they have not finished any episode yet.
 */
data class Progress(
    val season: Int,
    val episode: Int,
) {
    companion object {
        val START = Progress(season = 1, episode = 0)
    }
}
