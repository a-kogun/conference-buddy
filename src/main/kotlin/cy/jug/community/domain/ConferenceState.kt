package cy.jug.community.domain

/** UI-facing state of the conference agenda load. */
sealed interface ConferenceState {
    /** Nothing requested yet. */
    data object Idle : ConferenceState

    /** A refresh is in flight. */
    data object Loading : ConferenceState

    /** Agenda loaded successfully, sorted by start time. */
    data class Loaded(val sessions: List<Session>) : ConferenceState

    /** Refresh failed; [message] is safe to surface to the user. */
    data class Error(val message: String) : ConferenceState
}
