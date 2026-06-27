package com.mohdk.watched.domain.model

/** A logged title is either a movie or a TV show. */
enum class MediaType { MOVIE, TV }

/**
 * Identifies a title uniquely. TMDB movie and tv ids are separate sequences and can
 * collide, so the local key is the pair, not the id alone.
 */
data class MediaKey(val tmdbId: Int, val mediaType: MediaType)
