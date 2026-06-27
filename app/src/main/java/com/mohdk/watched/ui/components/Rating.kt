package com.mohdk.watched.ui.components

/**
 * Formats an internal 1..10 rating (where each half-star is 1 unit) as a star
 * string, e.g. 9 -> "4.5", 8 -> "4". Returns null for an unrated entry.
 */
fun formatRating(rating: Int?): String? {
    if (rating == null) return null
    val stars = rating / 2.0
    return if (stars % 1.0 == 0.0) stars.toInt().toString() else stars.toString()
}
