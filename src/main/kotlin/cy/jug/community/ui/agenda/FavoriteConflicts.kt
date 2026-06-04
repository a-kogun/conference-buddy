package cy.jug.community.ui.agenda

import cy.jug.community.domain.Session

/** A pending favorite that overlaps existing favorites; the user resolves how to proceed. */
data class ConflictPrompt(val candidate: Session, val conflicts: List<Session>)

/** True when two sessions overlap in time (half-open intervals: touching edges don't conflict). */
fun overlaps(a: Session, b: Session): Boolean = a.start < b.end && b.start < a.end

/**
 * Favorited sessions whose time overlaps [candidate] (excluding itself). Used to warn about
 * double-booking before adding [candidate] to the preference list.
 */
fun findConflicts(candidate: Session, favorites: List<Session>): List<Session> =
    favorites.filter { it.id != candidate.id && overlaps(candidate, it) }
