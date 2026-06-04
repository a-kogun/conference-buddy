<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# Conference Buddy Changelog

## [Unreleased]

## [1.0.0]

### Added

- Multi-conference picker on first launch: chronological, grouped by year, live conference flagged
  **● Now**. Built-in conferences: jPrime 2026 (live), jPrime 2025 (past), IntelliJ IDEA Conf 2026.
- Add a conference from a known organizer link (jPrime, IntelliJ IDEA Conf).
- Schedule browser with day tabs and track filter (Hall A / Hall B / Workshops), plus a session
  detail screen (speaker, abstract, time, hall, links).
- Time-aware agenda: pre-event countdown, live "● NOW" highlight with auto-scroll and dimmed past
  sessions, and a post-event archive view.
- Per-conference preference list (star a session); favorites-only filter; conflict detection when
  adding overlapping sessions, with "replace" / "keep current".
- Reminders before favorited sessions start, via IDE notifications.
- Hourly schedule re-check with a notification summarizing added / updated / removed sessions.
- Session materials and links (slides / source / recordings / speaker socials), with example
  placeholders when materials aren't published yet.
- Venue screen: location, map, recordings channel, and tracks.

### Data sources

- jPrime: public `/pwa/findSessionsByHall` endpoint plus `/agenda/{id}` link scraping.
- Other conferences: curated bundled sample data (IntelliJ IDEA Conf 2026 from its landing page).

### Tech

- Compose for Desktop + Jewel UI in an IDE tool window; targets IntelliJ IDEA 2026.1 (build 261).
- Pure, unit-tested business logic (62 tests).
