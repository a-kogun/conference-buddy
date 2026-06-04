package cy.jug.community.reminders

import cy.jug.community.domain.Session
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/** Timezone the conference schedule is expressed in (jPrime is held in Sofia). */
val CONFERENCE_ZONE: TimeZone = TimeZone.of("Europe/Sofia")

/**
 * Picks favorite sessions that should trigger a reminder right now: those starting within the next
 * [leadMinutes] (and not already started), that the user favorited and hasn't been reminded about.
 *
 * Pure and timezone-agnostic — [now] and session times are differenced in a single fixed zone, so
 * the offset cancels out. The caller supplies [now] already converted to [CONFERENCE_ZONE].
 */
fun dueReminders(
    sessions: List<Session>,
    favoriteIds: Set<Int>,
    now: LocalDateTime,
    leadMinutes: Int,
    alreadyNotified: Set<Int>,
): List<Session> {
    val nowInstant = now.toInstant(TimeZone.UTC)
    return sessions.filter { session ->
        if (session.id !in favoriteIds || session.id in alreadyNotified) return@filter false
        val minutesUntilStart = (session.start.toInstant(TimeZone.UTC) - nowInstant).inWholeMinutes
        minutesUntilStart in 0..leadMinutes
    }
}
