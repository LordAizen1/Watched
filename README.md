# Watched

[![CI](https://github.com/LordAizen1/Watched/actions/workflows/ci.yml/badge.svg)](https://github.com/LordAizen1/Watched/actions/workflows/ci.yml)

A small Android app I built to keep track of the movies and shows I am watching, the ones
I have finished, and the ones I still want to get to. It runs on my phone, keeps my list
on the device, and lets me log something in a few seconds.

| Library | Where to watch | Watching | Filters |
| --- | --- | --- | --- |
| ![Library](screenshots/library.jpg) | ![Where to watch](screenshots/where-to-watch.jpg) | ![Watching](screenshots/watching.jpg) | ![Filters](screenshots/filters.jpg) |

## Download

Get the APK from the [latest release](https://github.com/LordAizen1/Watched/releases/latest).
It needs Android 7.0 or newer.

1. Download the `.apk` file on your phone and open it.
2. Android asks you to allow installs from your browser or file app. Allow it.
3. If Play Protect warns that it does not know the developer, choose to install anyway.

Updates are not automatic. Download the newer APK and install it over the one you have.
Your library lives only on your phone, so export a backup (Profile, then Backup) before
you uninstall the app or switch phones.

## The problem

I watch a fair amount of films and series, and I kept losing track. My "watchlist" was
spread across screenshots, a Notes file, and my memory, which is the least reliable of
the three. I would forget whether I had already seen something, which episode I was on,
or that a friend had recommended it two months ago. The streaming apps each keep their
own list, but nothing keeps mine in one place across all of them.

I did not want a social network for films or a review site. I wanted a private logbook:
add a title fast and find it again later. That is the whole idea.

## My idea

One personal library, three lists: Watching, Watchlist and Watched. Search pulls real
movie and show data from TMDB so I am not typing titles and posters by hand, but
everything I save lives in a local database on the device, so the library still works on a
plane or a bad connection. There is no account and nothing to sign up for.

It is also a portfolio project. I wanted one app that shows I can build a real Android
codebase from the database up to the screen, so I have been deliberate about the
architecture and the small UX details instead of just bolting features on.

## What it does right now

- Search TMDB for movies or shows, with live results as I type. Add anything to Watching,
  Watchlist or Watched straight from the result, or open it first to read about it.
- Track series by season and episode, with a progress bar built from the episodes that
  have aired, and the next air date when TMDB knows it.
- See where a title can be watched in my country (stream, free, rent or buy), with each
  service's logo and name.
- A Library home with the controls pinned to the top, a carousel of the last five titles I
  watched, and a poster grid that fits two or three columns to the screen.
- Filter by movie or series, streaming service, genre, original language and decade. Sort
  by date added, watch date, title or release year, in either direction.
- A detail screen for any title: poster, overview and one switch to move it between lists.
  Holding a poster on the grid does the same, or removes it.
- A local profile (name and a photo from the gallery) and a running count of what I have
  logged.
- A Stats screen: your totals (this year, all time, watchlist), a movies vs series split,
  a watched-per-month chart, and your top genres, all drawn by hand in Compose with no
  charting library. It ends on a movie quote that rotates daily.
- Export the library to a file and import it again, on the same phone or a new one.
- Works offline. The library is stored on the device, and episode counts, streaming
  services and posters are cached once they have been loaded.

## Built with

- Kotlin, Jetpack Compose, Material 3
- MVVM, one immutable UI state per screen
- Room for the local database (the single source of truth), with migrations so updates
  keep your library
- Retrofit and kotlinx.serialization for the TMDB API
- Hilt for dependency injection
- Coroutines and Flow throughout
- Navigation Compose
- Coil 3 for image loading
- DataStore for the profile
- JUnit unit tests with GitHub Actions CI (lint and tests on every push)
- minSdk 24 (java.time via core library desugaring), targetSdk 36

## Run it yourself

You need Android Studio and a free API key from
[TMDB](https://www.themoviedb.org/settings/api).

1. Clone the repo.
2. Add your key (the v3 "API Key") to `local.properties` in the project root:

   ```
   TMDB_API_KEY=your_key_here
   ```

3. Open the project in Android Studio and run the `app` configuration.

`local.properties` is ignored by git, so your key stays on your machine.

## How it is put together

The code is split the way I think about it:

- `data` holds Room (`local`), the TMDB client (`remote`), the repository that joins them
  (`repo`), backup files (`backup`), the profile store (`profile`) and the country lookup
  (`region`). The repository is the one place that decides what comes from the network and
  what comes from the database. Nothing above it knows the difference.
- `domain` is plain Kotlin: the models the UI speaks in, plus the logic for episode
  progress, streaming service listings and stats.
- `ui` has a package per screen (library, search, detail, stats, profile) plus shared
  `components`, `theme`, and `nav`. Each screen has a ViewModel that exposes its state as
  flows.
- `di` holds the Hilt modules.

A saved title is stored as a snapshot of its facts plus a personal layer (list, dates and
episode progress), keyed by (tmdbId, mediaType) because movie and TV ids can collide.
Snapshotting the facts locally is what lets everything render offline.

## Design notes

The look is near black with a single purple accent, used mostly on things you can
interact with. Two fonts: Space Grotesk for the body and Instrument Serif in italic for
the title accents. I kept the loading honest too. Posters shimmer while they download,
search shows skeleton rows on the first fetch, and screens that read from the local
database don't fake a spinner they don't need.

## Roadmap

- Pin posters into the disk cache when a title is added, so even artwork I have not opened
  yet works fully offline.
- A search to library UI test (the stats math, repository, filtering and episode tracking
  already have unit tests, and CI runs them on every push).
- Pagination on search.

## Data and attribution

This product uses the TMDB API but is not endorsed or certified by TMDB. All movie and
show data and images come from The Movie Database (https://www.themoviedb.org). Streaming
availability comes from JustWatch (https://www.justwatch.com), through TMDB.
