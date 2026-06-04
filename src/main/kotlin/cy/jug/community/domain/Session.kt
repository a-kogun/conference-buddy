package cy.jug.community.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/**
 * A single agenda slot. Talks carry a [speaker] (and optional [coSpeaker]) and a [description];
 * breaks and other shared slots (registration, lunch, raffle) have none and are marked [isBreak].
 *
 * [halls] holds every hall a slot runs in: a talk runs in exactly one ("Hall A"), while shared
 * slots run in all halls (so they carry both). See [cy.jug.community.data.ConferenceRepository].
 */
data class Session(
    val id: Int,
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val halls: Set<String>,
    val speaker: String? = null,
    val coSpeaker: String? = null,
    val description: String? = null,
) {
    /** A slot with no speaker is a non-talk (registration, break, lunch, raffle, opening). */
    val isBreak: Boolean get() = speaker == null

    /** Conference day this slot belongs to, used for grouping the agenda by day. */
    val day: LocalDate get() = start.date

    /** Speaker line for display, joining co-speaker when present. */
    val speakerLine: String?
        get() = when {
            speaker == null -> null
            coSpeaker.isNullOrBlank() -> speaker
            else -> "$speaker & $coSpeaker"
        }
}
