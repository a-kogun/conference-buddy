package cy.jug.community.ui.agenda

import cy.jug.community.session
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConferenceTimingTest {

    // Earliest start = Jun 3 10:00, latest end = Jun 4 11:00.
    private val program = listOf(
        session(252, startHour = 10, day = 3),         // 10:00–11:00 Jun 3
        session(268, startHour = 10, day = 4),         // 10:00–11:00 Jun 4
    )

    @Test
    fun `before start counts whole days until first day`() {
        val phase = conferencePhase(program, LocalDateTime(2026, 6, 1, 9, 0))
        assertEquals(ConferencePhase.BeforeStart(2), phase)
    }

    @Test
    fun `before first session on day one is starts-today`() {
        val phase = conferencePhase(program, LocalDateTime(2026, 6, 3, 9, 0))
        assertEquals(ConferencePhase.BeforeStart(0), phase)
    }

    @Test
    fun `within the window is ongoing`() {
        assertEquals(ConferencePhase.Ongoing, conferencePhase(program, LocalDateTime(2026, 6, 3, 10, 30)))
        assertEquals(ConferencePhase.Ongoing, conferencePhase(program, LocalDateTime(2026, 6, 4, 10, 30)))
    }

    @Test
    fun `after last session is ended`() {
        assertEquals(ConferencePhase.Ended, conferencePhase(program, LocalDateTime(2026, 6, 4, 11, 30)))
        assertEquals(ConferencePhase.Ended, conferencePhase(program, LocalDateTime(2026, 6, 5, 9, 0)))
    }

    @Test
    fun `empty program has no phase`() {
        assertNull(conferencePhase(emptyList(), LocalDateTime(2026, 6, 3, 10, 0)))
    }

    @Test
    fun `session timing transitions past ongoing upcoming`() {
        val talk = session(1, startHour = 10, endHour = 11) // 10:00–11:00 Jun 3
        assertEquals(SessionTiming.UPCOMING, sessionTiming(talk, LocalDateTime(2026, 6, 3, 9, 59)))
        assertEquals(SessionTiming.ONGOING, sessionTiming(talk, LocalDateTime(2026, 6, 3, 10, 0)))
        assertEquals(SessionTiming.ONGOING, sessionTiming(talk, LocalDateTime(2026, 6, 3, 10, 59)))
        assertEquals(SessionTiming.PAST, sessionTiming(talk, LocalDateTime(2026, 6, 3, 11, 0)))
        assertEquals(SessionTiming.PAST, sessionTiming(talk, LocalDateTime(2026, 6, 3, 12, 0)))
    }
}
