package com.mohdk.watched.data.remote

import com.mohdk.watched.domain.model.Movie
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbSearchResponseDto(
    val page: Int = 0,
    val results: List<TmdbMovieDto> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 0,
    @SerialName("total_results") val totalResults: Int = 0,
)

@Serializable
data class TmdbMovieDto(
    val id: Int,
    val title: String = "",
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    val overview: String? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
)

/** Maps a TMDB search result to the domain [Movie]. Year comes from the release date's
 *  leading four characters; genres are resolved from ids via [TmdbGenres]. */
fun TmdbMovieDto.toMovie(): Movie = Movie(
    tmdbId = id,
    title = title,
    year = releaseDate?.take(4)?.toIntOrNull(),
    posterPath = posterPath,
    synopsis = overview?.ifBlank { null },
    genres = genreIds.mapNotNull { TmdbGenres.name(it) },
)
