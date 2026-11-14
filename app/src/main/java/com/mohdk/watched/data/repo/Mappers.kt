package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.MovieSnapshotEntity
import com.mohdk.watched.data.local.UserMovieView
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.UserMovie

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
)
