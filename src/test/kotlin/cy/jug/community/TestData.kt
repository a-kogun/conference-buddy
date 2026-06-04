package cy.jug.community

import cy.jug.community.domain.Session
import kotlinx.datetime.LocalDateTime

/** Builds a [Session] for tests; defaults to a one-hour Hall A talk on June 3, 2026. */
fun session(
    id: Int,
    title: String = "Session $id",
    startHour: Int = 10,
    startMinute: Int = 0,
    endHour: Int = startHour + 1,
    endMinute: Int = startMinute,
    day: Int = 3,
    halls: Set<String> = setOf("Hall A"),
    speaker: String? = "Speaker $id",
    coSpeaker: String? = null,
    description: String? = null,
): Session = Session(
    id = id,
    title = title,
    start = LocalDateTime(2026, 6, day, startHour, startMinute),
    end = LocalDateTime(2026, 6, day, endHour, endMinute),
    halls = halls,
    speaker = speaker,
    coSpeaker = coSpeaker,
    description = description,
)
