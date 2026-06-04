package cy.jug.community.ui.conferences

import cy.jug.community.domain.Conference
import kotlinx.datetime.LocalDate

/** A conference plus whether it is happening on [today]. */
data class ConferenceListItem(val conference: Conference, val isCurrent: Boolean)

/** Conferences for one calendar year, in chronological order. */
data class ConferenceYearGroup(val year: Int, val items: List<ConferenceListItem>)

/**
 * Orders conferences chronologically by start date and groups them by year (years ascending),
 * flagging the one happening on [today] as current.
 */
fun groupConferencesByYear(conferences: List<Conference>, today: LocalDate): List<ConferenceYearGroup> =
    conferences.sortedWith(compareBy({ it.start }, { it.end }, { it.name }))
        .groupBy { it.start.year }
        .toSortedMap()
        .map { (year, list) ->
            ConferenceYearGroup(year, list.map { ConferenceListItem(it, isCurrent(it, today)) })
        }

private fun isCurrent(conference: Conference, today: LocalDate): Boolean =
    today >= conference.start && today <= conference.end

/** Human-readable start–end range, e.g. "3–4 Jun 2026", "20 Jun 2026", "30 Jun – 2 Jul 2026". */
fun formatConferenceDates(start: LocalDate, end: LocalDate): String {
    val mon = { date: LocalDate -> date.month.name.lowercase().replaceFirstChar(Char::uppercaseChar).take(3) }
    return when {
        start == end -> "${start.dayOfMonth} ${mon(start)} ${start.year}"
        start.year == end.year && start.month == end.month ->
            "${start.dayOfMonth}–${end.dayOfMonth} ${mon(start)} ${start.year}"
        start.year == end.year ->
            "${start.dayOfMonth} ${mon(start)} – ${end.dayOfMonth} ${mon(end)} ${start.year}"
        else ->
            "${start.dayOfMonth} ${mon(start)} ${start.year} – ${end.dayOfMonth} ${mon(end)} ${end.year}"
    }
}
