# Movie Tracker — Product Requirements Document

> **Purpose of this doc:** A starting spec to hand to Claude Code as context, and a reference you and it can argue over. Nothing here is sacred — the open questions at the bottom are *meant* to be debated. Treat decisions marked **[DEBATE]** as conversation starters, not settled law.

---

## 1. Problem & Premise

I watch a lot of movies. Over the years I lose track of what I've seen and when — memory doesn't serve well for something this trivial-but-cumulative. I also want a place to park movies I intend to watch. Existing apps exist (Letterboxd etc.), but this is a personal tool, built to (a) actually solve my problem and (b) demonstrate production-grade Android engineering for my portfolio.

**Success for me as a user:** I can log a movie in under 10 seconds, find anything I've watched, and see interesting patterns over time.

**Success as a portfolio piece:** The app demonstrates modern Android architecture, offline-first design, clean state handling, DI, and testing — and I can explain every decision in an interview.

---

## 2. Target Platform & Stack

| Concern | Choice | Why (the interview answer) |
|---|---|---|
| Language | Kotlin | Standard for modern Android |
| UI | Jetpack Compose + Material 3 | Declarative, current, maps to M3 Figma kit |
| Architecture | MVVM (consider MVI for one screen) | Testable, clear separation |
| Local DB | Room | Offline-first source of truth |
| Networking | Retrofit + OkHttp + kotlinx.serialization | TMDB API |
| Async | Coroutines + Flow | Reactive data streams |
| DI | Hilt | Standard, testable wiring |
| Navigation | Navigation Compose | Multi-screen flow |
| Image loading | Coil | Compose-native poster loading + caching |
| Charts (stats) | Vico (or hand-rolled Compose) | **[DEBATE]** library vs. build it |
| Min SDK | 26 (Android 8) — **[DEBATE]** | Covers ~95%+ devices |

**External dependency:** TMDB API (themoviedb.org). Requires a free API key. Key MUST stay out of committed code — store in `local.properties`, expose via `BuildConfig`. ("How I handled secrets" is a small but noticed interview point.)

---

## 3. Core Concept

A personal movie log. Search movies via TMDB, then either:
- Mark as **Watched** (with watch date, personal rating, notes), or
- Add to **Watchlist** (to-watch).

Browse history, edit entries, and see stats over time. Works fully offline for your own logged data.

---

## 4. Screens

### 4.1 Search
- Text query → TMDB search results (poster, title, year)
- Tap a result → opens detail / quick-add sheet
- **States:** idle/empty prompt, loading, results, no-results, network error
- Debounced input (don't fire a request per keystroke — good thing to implement deliberately)

### 4.2 My Movies
- Tabbed: **Watched** | **Watchlist**
- Each item: poster thumbnail, title, year, (watched: rating + date)
- Sort: by date added, watch date, rating, title
- Filter: by genre **[DEBATE — phase 5 or core?]**
- **States:** empty (with a friendly "search to add your first movie"), populated

### 4.3 Movie Detail
- Poster, title, year, synopsis, genres (from cached TMDB snapshot)
- Your personal layer: status, watch date, rating, free-text notes
- Actions: edit, delete, move watchlist→watched
- Must render fully offline from local data

### 4.4 Stats (the showcase screen)
- Movies watched per month (bar/line chart)
- Genre breakdown (favorite genres)
- Rating distribution
- Totals: this year, all time, watchlist count
- This screen is where the "memory over years" pain gets solved AND it's the best demo screen — invest in making it look good.

---

## 5. Data Model

The key design decision: **separate movie facts (from TMDB) from your personal data.**

```
// Cached snapshot of TMDB data — survives offline & TMDB changes
MovieSnapshot(
    tmdbId: Int [PK],
    title: String,
    year: Int?,
    posterPath: String?,
    synopsis: String?,
    genres: List<String>,   // stored via type converter
    cachedAt: Long
)

// Your personal entry — the heart of the app
UserEntry(
    id: Long [PK, autogen],
    tmdbId: Int [FK -> MovieSnapshot],
    status: Status,          // WATCHED | WATCHLIST
    watchedDate: LocalDate?, // null if watchlist
    userRating: Int?,        // 1-10 or 1-5 [DEBATE]
    notes: String?,
    addedDate: LocalDate
)

enum Status { WATCHED, WATCHLIST }
```

**Why snapshot the movie locally instead of just storing tmdbId and re-fetching?**
Offline-first means you can't depend on re-fetching. If you're on a plane, your watched list must still show posters, titles, synopses. Snapshot it. (Push Claude on this — it's a legitimate design argument and the correct answer for this app's goals.)

---

## 6. Architecture Layers

```
UI (Composables) 
   ↕ observes StateFlow
ViewModel (per screen) — holds UiState, no Android framework deps
   ↕ calls
Repository — single source of truth, decides local vs. remote
   ↙           ↘
Room DAO      Retrofit API (TMDB)
```

- ViewModels expose a single `UiState` sealed interface / data class per screen (Loading / Success / Error / Empty).
- Repository owns the "search hits network, but my data comes from Room" logic.
- Nothing above the repository knows whether data came from disk or network.

---

## 7. Build Phases

Build incrementally — **read every diff, understand before moving on.**

**Phase 1 — Foundation**
Project setup, Hilt, Room schema (MovieSnapshot + UserEntry), a *fake* repository returning hardcoded data. Get the architecture skeleton + navigation working before any network. Verify the app runs with fake data.

**Phase 2 — TMDB Networking**
Retrofit setup, API key via BuildConfig, search endpoint, DTOs + mappers. Wire the Search screen to real results. Implement debounce.

**Phase 3 — Persistence**
Mark watched / add to watchlist → write to Room. My Movies screen reads from Room via Flow. Real source-of-truth established.

**Phase 4 — Detail + Edit**
Notes, ratings, watch dates, delete, status change. **Offline test:** enable airplane mode, confirm your whole log + posters still load. (Coil disk cache handles posters.)

**Phase 5 — Stats**
Aggregate Room queries, chart(s), totals. Make it visually impressive.

**Phase 6 — Polish & Portfolio**
- All empty/error/loading states audited
- A handful of ViewModel unit tests (stats calc, filtering, status transitions)
- 1–2 UI/instrumented tests
- GitHub Actions CI (lint + test on push)
- README with screenshots/GIFs + architecture diagram

---

## 8. Testing Strategy

| What | How |
|---|---|
| Stats calculations | Unit tests on ViewModel / use-case (pure logic, very testable) |
| Filtering / sorting | Unit tests |
| Status transitions (watchlist→watched) | Unit tests on repository with fake DAO |
| Repository local/remote logic | Unit tests with fake API + in-memory Room |
| Critical UI flow (search→add→appears in list) | Compose UI test |

Aim for *meaningful* tests on logic, not coverage theater. Being able to say "I test my ViewModels with a fake repository" is the point.

---

## 9. Design Direction

- **North star aesthetic:** Letterboxd — dark, poster-forward, clean typography. Don't clone; take the *feel*.
- **Design in:** Material 3 Figma kit + Material Theme Builder. Pick a color seed, generate the theme, hand the same tokens to `Theme.kt` so mockups and app match.
- Posters do the visual heavy lifting — lean on grid/list layouts that let artwork breathe.
- Invest in the Stats screen and empty states; they're what make it look finished vs. bootcamp-default.

---

## 10. Explicitly Out of Scope (v1)

Resisting scope creep is itself a good engineering signal. NOT building in v1:
- User accounts / cloud sync / multi-device
- Social features (following, sharing, comments)
- TV shows / episodes (movies only)
- Streaming-availability ("where to watch")
- Recommendations engine
- Multiple lists beyond Watched/Watchlist

---

## 11. Open Questions — [DEBATE WITH CLAUDE]

These are deliberate conversation starters. Reasoning through them is the learning, and they become your interview stories.

1. **Watchlist tags/mood** ("rainy day," "with friends," "Oscar bait")? I add future movies, so maybe useful. *My lean: ship without, add in phase 5 if I miss it. Restraint is a story.*
2. **Rating scale:** 1–5 stars vs. 1–10? Half-stars? What's least friction for fast logging?
3. **Genre filter:** core (phase 2) or polish (phase 5)?
4. **Charts:** pull in Vico, or hand-roll in Compose? (Trade-off: dependency weight + "I can use libraries" vs. "I can draw on a Canvas.")
5. **MVI for one screen?** Worth introducing MVI on Search to demonstrate range, or keep MVVM consistent everywhere for simplicity?
6. **Re-fetch policy:** if a cached snapshot is old, do I ever refresh it? When? Or is "cache forever" fine for v1?
7. **Min SDK:** how low do I go? Trade reach vs. modern-API convenience.
8. **Duplicate handling:** what if I search and add a movie already in my list? Block, warn, or silently update?

---

*This is a living doc. Decisions should change as you build and argue — when they do, note *why* in a changelog so the reasoning survives into interview prep.*
