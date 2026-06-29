# Watched

[![CI](https://github.com/LordAizen1/Watched/actions/workflows/ci.yml/badge.svg)](https://github.com/LordAizen1/Watched/actions/workflows/ci.yml)

A small Android app I built to keep track of the movies and shows I have watched, and
the ones I still want to get to. It runs on my phone, holds my own list offline, and
lets me log something in a few seconds.

## The problem

I watch a fair amount of films and series, and I kept losing track. My "watchlist" was
spread across screenshots, a Notes file, and my memory, which is the least reliable of
the three. I would forget whether I had already seen something, or what I thought of it,
or that a friend had recommended it two months ago. The streaming apps each keep their
own list, but nothing keeps mine in one place across all of them.

I did not want a social network for films or a review site. I wanted a private logbook:
add a title fast, give it a rating if I feel like it, jot a note, and find it again
later. That is the whole idea.

## My idea

One personal library, two lists: things I have Watched and things on my Watchlist.
Search pulls real movie and show data from TMDB so I am not typing titles and posters by
hand, but everything I actually save lives in a local database on the device, so the app
still works on a plane or a bad connection. Adding a title should take under ten seconds.
The rest (ratings, notes, stats) is there when I want it and out of the way when I don't.

It is also a portfolio project. I wanted one app that shows I can build a real Android
codebase from the database up to the screen, so I have been deliberate about the
architecture and the small UX details instead of just bolting features on.

## What it does right now

- Search TMDB for movies or shows, with live results as I type. Add anything to Watched
  or Watchlist straight from the result, or open it first to read about it.
- A Library home split into Watched and Watchlist, with a featured carousel, a genre
  filter, sorting (date added, watch date, rating, title), and a quick local search over
  what I have saved.
- A detail screen for any title: poster, overview, my half-star rating, and a notes
  field. The same screen works for a title I have not saved yet, it just shows Add
  buttons instead.
- Manage what is already saved: move a title between Watched and Watchlist, or remove it,
  either from a hold-to-open menu on the grid or from the detail screen.
- A local profile (name and a photo from the gallery) and a running count of what I have
  logged.
- A Stats screen: your totals (this year, all time, watchlist), a movies vs series split,
  a watched-per-month chart, and your top genres, all drawn by hand in Compose with no
  charting library. It ends on a movie quote that rotates daily.
- Posters and the whole library render offline once they have been seen, since the data
  is cached on the device.

## Screenshots

| Library | Search | Stats | Profile |
| --- | --- | --- | --- |
| ![Library](screenshots/library.jpg) | ![Search](screenshots/search.jpg) | ![Stats](screenshots/stats.jpg) | ![Profile](screenshots/profile.jpg) |

## Built with

- Kotlin, Jetpack Compose, Material 3
- MVVM, one immutable UI state per screen
- Room for the local database (the single source of truth)
- Retrofit and kotlinx.serialization for the TMDB API
- Hilt for dependency injection
- Coroutines and Flow throughout
- Navigation Compose
- Coil 3 for poster loading
- DataStore for the profile
- JUnit unit tests with GitHub Actions CI (lint and tests on every push)
- minSdk 24 (java.time via core library desugaring), targetSdk 36

## How it is put together

The code is split the way I think about it:

- `data` holds Room (`local`), the TMDB client (`remote`), the repository that joins them
  (`repo`), and the profile store (`profile`). The repository is the one place that
  decides what comes from the network and what comes from the database. Nothing above it
  knows the difference.
- `domain/model` is the plain Kotlin the UI speaks in (Movie, UserMovie, Status, and so
  on).
- `ui` has one package per screen (library, search, detail, stats, profile) plus shared
  `components`, `theme`, and `nav`. Each screen has a ViewModel that exposes a single
  state flow.
- `di` holds the Hilt modules.

A saved title is stored as a snapshot of its facts plus a personal layer (status, rating,
notes, dates), keyed by (tmdbId, mediaType) because movie and TV ids can collide.
Snapshotting the facts locally is what lets everything render offline.

## Design notes

The look is near black with a single purple accent, and the accent only shows up on
things you can interact with. Two fonts: Space Grotesk for the body and Instrument Serif
in italic for the title accents. I kept the loading honest too. Posters shimmer while
they download, search shows skeleton rows on the first fetch, and screens that read from
the local database don't fake a spinner they don't need.

## Roadmap

- Pin posters into the disk cache when a title is added, so even artwork I have not opened
  yet works fully offline.
- A search to library UI test (the stats math, repository, and library filtering already
  have unit tests, and CI runs them on every push).
- Small extras: pagination on search and a media-type filter on the Library grid.

## Data and attribution

This product uses the TMDB API but is not endorsed or certified by TMDB. All movie and
show data and images come from The Movie Database (https://www.themoviedb.org).
