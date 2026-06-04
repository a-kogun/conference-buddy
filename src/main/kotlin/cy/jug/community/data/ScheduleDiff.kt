package cy.jug.community.data

import cy.jug.community.domain.Session

/** Difference between two schedule snapshots, by session id. */
data class ScheduleDiff(
    val added: List<Session>,
    val removed: List<Session>,
    val changed: List<Session>,
) {
    val hasChanges: Boolean get() = added.isNotEmpty() || removed.isNotEmpty() || changed.isNotEmpty()
    val totalChanges: Int get() = added.size + removed.size + changed.size
}

/**
 * Compares schedules by id: [ScheduleDiff.added]/[ScheduleDiff.removed] for ids that appeared or
 * disappeared, [ScheduleDiff.changed] for ids whose session details (time/title/hall/speaker) differ.
 * [Session] is a data class, so structural inequality detects any field change.
 */
fun diffSchedules(old: List<Session>, new: List<Session>): ScheduleDiff {
    val oldById = old.associateBy { it.id }
    val newById = new.associateBy { it.id }
    return ScheduleDiff(
        added = new.filter { it.id !in oldById },
        removed = old.filter { it.id !in newById },
        changed = new.filter { current -> oldById[current.id]?.let { it != current } == true },
    )
}
