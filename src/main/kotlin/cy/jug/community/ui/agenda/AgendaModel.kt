package cy.jug.community.ui.agenda

import cy.jug.community.domain.ConferenceState
import cy.jug.community.domain.Session
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** Hall selection for the agenda. [All] shows every hall; [Only] narrows to one hall. */
sealed interface HallFilter {
    data object All : HallFilter
    data class Only(val hall: String) : HallFilter

    fun matches(session: Session): Boolean = when (this) {
        All -> true
        // Shared slots (breaks, lunch) carry every hall, so they stay visible under any hall.
        is Only -> hall in session.halls
    }

    val label: String get() = when (this) {
        All -> "All"
        is Only -> hall
    }
}

/** Rendering state for the agenda screen, derived purely from repository state + user selections. */
sealed interface AgendaUiState {
    data object Loading : AgendaUiState
    data class Error(val message: String) : AgendaUiState
    data object Empty : AgendaUiState

    data class Loaded(
        val days: List<LocalDate>,
        val selectedDay: LocalDate,
        val halls: List<String>,
        val hallFilter: HallFilter,
        val favoriteIds: Set<Int>,
        val showFavoritesOnly: Boolean,
        val sessions: List<Session>,
        val phase: ConferencePhase?,
        val now: LocalDateTime?,
    ) : AgendaUiState
}

/** Distinct conference days in chronological order. */
fun conferenceDays(sessions: List<Session>): List<LocalDate> =
    sessions.map { it.day }.distinct().sorted()

/** All hall names present, in stable sorted order, for the hall filter chips. */
fun availableHalls(sessions: List<Session>): List<String> =
    sessions.flatMap { it.halls }.distinct().sorted()

/**
 * Sessions on [day] matching [hallFilter], sorted by start time then title. When [showFavoritesOnly]
 * is set, only sessions in [favoriteIds] are kept.
 */
fun filterSessions(
    sessions: List<Session>,
    day: LocalDate,
    hallFilter: HallFilter,
    favoriteIds: Set<Int> = emptySet(),
    showFavoritesOnly: Boolean = false,
): List<Session> =
    sessions.asSequence()
        .filter { it.day == day }
        .filter { hallFilter.matches(it) }
        .filter { !showFavoritesOnly || it.id in favoriteIds }
        .sortedWith(compareBy({ it.start }, { it.title }))
        .toList()

/**
 * Folds the raw [ConferenceState] plus the user's [requestedDay]/[hallFilter] into a screen state.
 *
 * The requested day is honored only when it is an actual conference day; otherwise it falls back to
 * the first day, so a stale selection (or the initial `null`) always resolves to something valid.
 */
fun buildAgendaState(
    conference: ConferenceState,
    requestedDay: LocalDate?,
    hallFilter: HallFilter,
    favoriteIds: Set<Int> = emptySet(),
    showFavoritesOnly: Boolean = false,
    now: LocalDateTime? = null,
): AgendaUiState = when (conference) {
    ConferenceState.Idle, ConferenceState.Loading -> AgendaUiState.Loading
    is ConferenceState.Error -> AgendaUiState.Error(conference.message)
    is ConferenceState.Loaded -> {
        val days = conferenceDays(conference.sessions)
        if (days.isEmpty()) {
            AgendaUiState.Empty
        } else {
            val phase = now?.let { conferencePhase(conference.sessions, it) }
            val day = requestedDay?.takeIf { it in days } ?: defaultDay(days, phase, now)
            AgendaUiState.Loaded(
                days = days,
                selectedDay = day,
                halls = availableHalls(conference.sessions),
                hallFilter = hallFilter,
                favoriteIds = favoriteIds,
                showFavoritesOnly = showFavoritesOnly,
                sessions = filterSessions(conference.sessions, day, hallFilter, favoriteIds, showFavoritesOnly),
                phase = phase,
                now = now,
            )
        }
    }
}

/** While the conference is ongoing, default to today; otherwise the first day. */
private fun defaultDay(days: List<LocalDate>, phase: ConferencePhase?, now: LocalDateTime?): LocalDate =
    if (phase is ConferencePhase.Ongoing && now != null && now.date in days) now.date else days.first()

/** "10:00–10:50" for the session's start/end times. */
fun formatTimeRange(session: Session): String =
    "%02d:%02d–%02d:%02d".format(
        session.start.hour, session.start.minute,
        session.end.hour, session.end.minute,
    )

/** "Wed, Jun 3" for a conference day tab. */
fun formatDayTab(date: LocalDate): String {
    val weekday = date.dayOfWeek.name.short()
    val month = date.month.name.short()
    return "$weekday, $month ${date.dayOfMonth}"
}

private fun String.short(): String =
    lowercase().replaceFirstChar(Char::uppercaseChar).take(3)
