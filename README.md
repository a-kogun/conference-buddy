# Conference Buddy

Your conference companion inside IntelliJ IDEA. Pick a conference, browse the schedule, build a
personal preference list, get reminders for upcoming sessions, find session materials and live
streams, and navigate the venue — all in a Compose-based tool window themed with
[Jewel](https://github.com/JetBrains/intellij-community/tree/master/platform/jewel).

Ships with **jPrime**; more conferences can be added.

## Features

- **Multiple conferences** — pick one on the first screen (chronological, grouped by year, the live
  one flagged **● Now**). Built-ins: jPrime 2026 (live), jPrime 2025 (past), IntelliJ IDEA Conf 2026.
  Add a conference from a known organizer link.
- **Schedule** — sessions by day and track (Hall A / Hall B / Workshops for jPrime), with talk
  details (speaker, abstract, time, hall).
- **Time-aware** — before the event shows a countdown; during the event auto-selects today,
  highlights the session happening now (**● NOW**), auto-scrolls to it, and dims finished talks;
  after the event shows the archive.
- **Preference list** — star sessions per conference; a star-only filter shows just your plan.
  Adding an overlapping session warns about the conflict and offers to replace or keep current.
- **Reminders** — IDE notifications a few minutes before a favorited session starts.
- **Schedule updates** — the agenda is re-checked hourly; changes are announced via notification.
- **Materials & links** — slides / source / recordings and speaker links on the detail screen
  (example placeholders are shown when an event hasn't published materials yet).
- **Venue** — location, map, recordings channel, and tracks.

## How it works

There is no public conference API. Conference Buddy uses:

- **jPrime (live)** — the public `GET /pwa/findSessionsByHall` endpoint used by the official PWA,
  plus light scraping of `/agenda/{id}` for speaker/material links (`JPrimeApiClient`, `JPrimeScraper`).
- **Other conferences** — curated bundled sample data (`SampleConferences`); IntelliJ IDEA Conf 2026
  uses real session titles/speakers read from its landing page.

Business logic (agenda state, timing, conflicts, diffing, parsing) is pure and unit-tested; the
Compose/Jewel layer is thin.

## Reuse in Kotlin Multiplatform

The architecture is deliberately portable. The pure domain/business logic (agenda state, conference
timing, favorite conflicts, schedule diffing, link parsing) has no IDE dependencies, and the UI is
plain Compose — only theming goes through Jewel. Both can be lifted into a **Kotlin Multiplatform**
project to ship **Android, iOS, and web** apps from the same code, swapping the thin IDE-specific
layer (tool window, services, notifications) for platform equivalents (Compose Multiplatform,
platform notifications, a shared `ViewModel`).

## Requirements

- IntelliJ IDEA **2026.1** (build 261) or any **2026.x** release — Community or Ultimate.
- JDK 21 (Gradle toolchain will fetch it if needed).

## Install

Conference Buddy isn't on the JetBrains Marketplace yet — install it from the packaged `.zip`.

**1. Get the `.zip`** — either:

- **Download a release** — grab `conference-buddy-<version>.zip` from the
  [Releases page](https://github.com/a-kogun/conference-buddy/releases/latest), or
- **Build it yourself** — run `./gradlew buildPlugin`; the artifact lands at
  `build/distributions/conference-buddy-<version>.zip`.

**2. Install it in the IDE:**

1. **Settings/Preferences** → **Plugins** (<kbd>⌘,</kbd> on macOS, <kbd>Ctrl+Alt+S</kbd> on Windows/Linux).
2. Click the **⚙️ gear** icon at the top → **Install Plugin from Disk…**
3. Select the downloaded/built `conference-buddy-<version>.zip` (pick the **zip itself**, don't unpack it).
4. **Restart the IDE** when prompted.

Open the **Conference Buddy** tool window from the right-hand toolbar to start.

> Do not unzip the archive — the IDE installs the plugin straight from the `.zip`.

## Build & run

```bash
./gradlew runIde          # launch a sandbox IDE with the plugin
./gradlew test            # run the unit tests
./gradlew buildPlugin     # produce build/distributions/conference-buddy-<version>.zip
./gradlew verifyPlugin    # verify plugin structure/compatibility
```

The first `runIde`/build downloads the IDE distribution, so it needs network access.

## Project layout

```
src/main/kotlin/cy/jug/community/
├── data/            ConferenceCatalog, ConferenceRepository, FavoritesService, ScheduleDiff
│   ├── api/         JPrimeApiClient (jPrime /pwa)
│   ├── scrape/      JPrimeScraper + SessionLinks parser (jsoup)
│   ├── source/      ConferenceDataSource + SampleConferences
│   └── dto/         SessionDto
├── domain/          Conference, Session, ConferenceState
├── reminders/       SessionReminderService, ScheduleWatchService, startup activity
└── ui/              Compose/Jewel: ConferenceBuddyApp, agenda/, venue/, conferences/
```

## Roadmap

- Live scraping of conference landing pages (currently bundled samples).
- Per-conference venue and timezone (currently jPrime-centric).
- Persisting genuinely user-added conferences; per-speaker screen; settings UI; i18n.
- Surveys / talk voting (only available behind jPrime's authenticated API).

## Credits

Built by [Cyprus JUG](https://jug.cy). Conference data © the respective organizers
([jPrime](https://jprime.io), [IntelliJ IDEA Conf](https://lp.jetbrains.com/intellij-idea-conf-2026/)).
UI inspired by the [KotlinConf app](https://github.com/JetBrains/kotlinconf-app); built with Jewel.

## License

Released under the [MIT License](LICENSE).
