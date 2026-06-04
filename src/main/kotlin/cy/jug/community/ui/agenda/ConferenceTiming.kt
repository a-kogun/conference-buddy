package cy.jug.community.ui.agenda

import cy.jug.community.domain.Session
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** Where "now" sits relative to the conference as a whole. */
sealed interface ConferencePhase {
    /** The conference hasn't started yet; [daysUntil] is whole calendar days until the first day (0 = today). */
    data class BeforeStart(val daysUntil: Int) : ConferencePhase

    /** Now is within the conference window. */
    data object Ongoing : ConferencePhase

    /** The last session has ended. */
    data object Ended : ConferencePhase
}

/** Where a single session sits relative to "now". */
enum class SessionTiming { PAST, ONGOING, UPCOMING }

/**
 * Classifies the conference relative to [now]: before the first session ([ConferencePhase.BeforeStart]),
 * within the window ([ConferencePhase.Ongoing]), or after the last session ([ConferencePhase.Ended]).
 * Returns `null` for an empty program.
 */
fun conferencePhase(sessions: List<Session>, now: LocalDateTime): ConferencePhase? {
    if (sessions.isEmpty()) return null
    val earliestStart = sessions.minOf { it.start }
    val latestEnd = sessions.maxOf { it.end }
    return when {
        now < earliestStart -> ConferencePhase.BeforeStart(daysBetween(now.date, earliestStart.date))
        now >= latestEnd -> ConferencePhase.Ended
        else -> ConferencePhase.Ongoing
    }
}

/** PAST once [now] reaches its end, ONGOING while running, UPCOMING before it starts. */
fun sessionTiming(session: Session, now: LocalDateTime): SessionTiming = when {
    now >= session.end -> SessionTiming.PAST
    now >= session.start -> SessionTiming.ONGOING
    else -> SessionTiming.UPCOMING
}

/** Whole calendar days from [from] to [to], never negative. */
private fun daysBetween(from: LocalDate, to: LocalDate): Int =
    (to.toEpochDays() - from.toEpochDays()).toInt().coerceAtLeast(0)
