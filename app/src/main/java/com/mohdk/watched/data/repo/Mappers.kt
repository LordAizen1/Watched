package com.mohdk.watched.data.repo

import com.mohdk.watched.data.local.MovieSnapshotEntity
import com.mohdk.watched.data.local.UserEntryWithSnapshot
import com.mohdk.watched.domain.model.Movie
import com.mohdk.watched.domain.model.UserMovie

fun Movie.toSnapshot(cachedAt: Long): MovieSnapshotEntity = MovieSnapshotEntity(
    tmdbId = tmdbId,
    title = title,
    year = year,
    posterPath = posterPath,
    synopsis = synopsis,
    genres = genres,
    cachedAt = cachedAt,
)

fun UserEntryWithSnapshot.toUserMovie(): UserMovie {
    val s = snapshot
    return UserMovie(
        entryId = entry.id,
        movie = Movie(
            tmdbId = s.tmdbId,
            title = s.title,
            year = s.year,
            posterPath = s.posterPath,
            synopsis = s.synopsis,
            genres = s.genres,
        ),
        status = entry.status,
        watchedDate = entry.watchedDate,
        rating = entry.userRating,
        notes = entry.notes,
        addedDate = entry.addedDate,
    )
}
