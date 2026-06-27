package com.mohdk.watched.data.remote

import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Movie
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbSearchResponseDto(
    val page: Int = 0,
    val results: List<TmdbMediaDto> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 0,
    @SerialName("total_results") val totalResults: Int = 0,
)

/**
 * A movie or TV result. The two share most fields but name them differently
 * (title/name, release_date/first_air_date). The endpoint we called tells us which type
 * it is, so the caller passes that in rather than relying on a media_type field.
 */
@Serializable
data class TmdbMediaDto(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    val overview: String? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
)

/** Maps a TMDB result to the domain [Movie] for the given [type]. */
fun TmdbMediaDto.toMovie(type: MediaType): Movie {
    val date = releaseDate ?: firstAirDate
    return Movie(
        tmdbId = id,
        mediaType = type,
        title = (title ?: name).orEmpty(),
        year = date?.take(4)?.toIntOrNull(),
        posterPath = posterPath,
        synopsis = overview?.ifBlank { null },
        genres = genreIds.mapNotNull { TmdbGenres.name(it, type) },
    )
}
