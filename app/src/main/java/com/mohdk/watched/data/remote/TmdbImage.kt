package com.mohdk.watched.data.remote

/**
 * Builds TMDB image URLs from the partial paths stored on a movie (e.g. "/abc.jpg").
 * Sizes are TMDB's standard buckets. Returns null when there is no path so callers
 * can fall back to a placeholder.
 */
object TmdbImage {
    private const val BASE = "https://image.tmdb.org/t/p/"

    fun posterUrl(path: String?, size: String = "w500"): String? =
        path?.let { "$BASE$size$it" }
}
