package com.mohdk.watched.domain.model

import java.util.Locale

/**
 * Readable name for a TMDB language code, e.g. "hi" -> "Hindi". TMDB mostly uses ISO 639-1 codes,
 * with two oddities: "cn" for Cantonese (not an ISO code) and "xx" for titles with no spoken
 * language. Returns null for a blank code, meaning the language is unknown.
 */
fun languageName(code: String?): String? {
    val c = code?.trim()?.lowercase().orEmpty()
    if (c.isEmpty()) return null
    return when (c) {
        "cn" -> "Cantonese"
        "xx" -> "No dialogue"
        else -> Locale.forLanguageTag(c).getDisplayLanguage(Locale.ENGLISH)
            .takeIf { it.isNotBlank() && !it.equals(c, ignoreCase = true) }
            ?: c.uppercase()
    }
}
