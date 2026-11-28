package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.MovieSnapshotEntity
import com.mohdk.watched.data.local.ShowInfoEntity
import com.mohdk.watched.data.local.UserMovieView
import com.mohdk.watched.data.remote.TmdbDetailDto
import com.mohdk.watched.domain.model.EpisodeRef
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.Progress
import com.mohdk.watched.domain.model.Season
import com.mohdk.watched.domain.model.ShowInfo
import com.mohdk.watched.domain.model.UserMovie
import java.time.LocalDate

fun Movie.toSnapshot(cachedAt: Long): MovieSnapshotEntity = MovieSnapshotEntity(
    tmdbId = tmdbId,
    mediaType = mediaType,
    title = title,
    year = year,
    posterPath = posterPath,
    synopsis = synopsis,
    genres = genres,
    cachedAt = cachedAt,
    originalLanguage = language,
)

fun MovieSnapshotEntity.toMovie(): Movie = Movie(
    tmdbId = tmdbId,
    mediaType = mediaType,
    title = title,
    year = year,
    posterPath = posterPath,
    synopsis = synopsis,
    genres = genres,
    language = originalLanguage?.ifBlank { null },
)

fun UserMovieView.toUserMovie(): UserMovie = UserMovie(
    entryId = entryId,
    movie = Movie(
        tmdbId = tmdbId,
        mediaType = mediaType,
        title = title,
        year = year,
        posterPath = posterPath,
        synopsis = synopsis,
        genres = genres,
        language = originalLanguage?.ifBlank { null },
    ),
    status = status,
    watchedDate = watchedDate,
    addedDate = addedDate,
    progress = progressOf(progressSeason, progressEpisode),
)

fun progressOf(season: Int?, episode: Int?): Progress? =
    if (season != null && episode != null) Progress(season, episode) else null

fun TmdbDetailDto.toShowInfoEntity(tmdbId: Int, fetchedAt: Long): ShowInfoEntity = ShowInfoEntity(
    tmdbId = tmdbId,
    seasons = encodeSeasons(
        seasons.map { Season(it.seasonNumber, it.episodeCount, parseDate(it.airDate)) },
    ),
    lastSeason = lastEpisodeToAir?.seasonNumber,
    lastEpisode = lastEpisodeToAir?.episodeNumber,
    nextSeason = nextEpisodeToAir?.seasonNumber,
    nextEpisode = nextEpisodeToAir?.episodeNumber,
    nextAirDate = parseDate(nextEpisodeToAir?.airDate),
    ended = status == "Ended" || status == "Canceled",
    fetchedAt = fetchedAt,
)

fun ShowInfoEntity.toShowInfo(): ShowInfo = ShowInfo(
    seasons = decodeSeasons(seasons),
    lastAired = if (lastSeason != null && lastEpisode != null) {
        EpisodeRef(lastSeason, lastEpisode, airDate = null)
    } else {
        null
    },
    nextToAir = if (nextSeason != null && nextEpisode != null) {
        EpisodeRef(nextSeason, nextEpisode, nextAirDate)
    } else {
        null
    },
    ended = ended,
)

// Seasons are small and always read together, so they live in one column as
// "number:count:epochDay" entries joined by "|" (the date part is empty when unknown).
private fun encodeSeasons(seasons: List<Season>): String =
    seasons.joinToString("|") { "${it.number}:${it.episodeCount}:${it.airDate?.toEpochDay() ?: ""}" }

private fun decodeSeasons(value: String): List<Season> =
    value.split("|").mapNotNull { entry ->
        val parts = entry.split(":")
        val number = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
        val count = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
        Season(number, count, parts.getOrNull(2)?.toLongOrNull()?.let(LocalDate::ofEpochDay))
    }

// TMDB sends dates as "2026-12-04", and an empty string or nothing when it has none.
private fun parseDate(value: String?): LocalDate? =
    value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
