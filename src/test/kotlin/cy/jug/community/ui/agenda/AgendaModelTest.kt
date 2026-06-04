package cy.jug.community.ui.agenda

import cy.jug.community.domain.ConferenceState
import cy.jug.community.session
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AgendaModelTest {

    private val jun3 = LocalDate(2026, 6, 3)
    private val jun4 = LocalDate(2026, 6, 4)

    // A small two-day, two-hall program with one shared break.
    private val program = listOf(
        session(44, "Break", startHour = 11, endHour = 11, startMinute = 0, endMinute = 15, halls = setOf("Hall A", "Hall B"), speaker = null),
        session(252, "Modern Java", startHour = 10, halls = setOf("Hall A")),
        session(253, "MCP Security", startHour = 10, halls = setOf("Hall B")),
        session(268, "Know Your Java", startHour = 10, day = 4, halls = setOf("Hall A")),
    )

    private fun loaded() = ConferenceState.Loaded(program)

    @Test
    fun `idle and loading map to Loading`() {
        assertSame(AgendaUiState.Loading, buildAgendaState(ConferenceState.Idle, null, HallFilter.All))
        assertSame(AgendaUiState.Loading, buildAgendaState(ConferenceState.Loading, null, HallFilter.All))
    }

    @Test
    fun `error carries message`() {
        val state = buildAgendaState(ConferenceState.Error("boom"), null, HallFilter.All)
        assertEquals(AgendaUiState.Error("boom"), state)
    }

    @Test
    fun `empty program maps to Empty`() {
        assertSame(AgendaUiState.Empty, buildAgendaState(ConferenceState.Loaded(emptyList()), null, HallFilter.All))
    }

    @Test
    fun `days are distinct and sorted`() {
        val state = buildAgendaState(loaded(), null, HallFilter.All) as AgendaUiState.Loaded
        assertEquals(listOf(jun3, jun4), state.days)
    }

    @Test
    fun `null requested day falls back to first day`() {
        val state = buildAgendaState(loaded(), null, HallFilter.All) as AgendaUiState.Loaded
        assertEquals(jun3, state.selectedDay)
    }

    @Test
    fun `invalid requested day falls back to first day`() {
        val stale = LocalDate(2025, 1, 1)
        val state = buildAgendaState(loaded(), stale, HallFilter.All) as AgendaUiState.Loaded
        assertEquals(jun3, state.selectedDay)
    }

    @Test
    fun `valid requested day is honored`() {
        val state = buildAgendaState(loaded(), jun4, HallFilter.All) as AgendaUiState.Loaded
        assertEquals(jun4, state.selectedDay)
        assertEquals(listOf(268), state.sessions.map { it.id })
    }

    @Test
    fun `available halls are sorted and distinct`() {
        val state = buildAgendaState(loaded(), null, HallFilter.All) as AgendaUiState.Loaded
        assertEquals(listOf("Hall A", "Hall B"), state.halls)
    }

    @Test
    fun `all-halls filter shows every session on the day`() {
        val state = buildAgendaState(loaded(), jun3, HallFilter.All) as AgendaUiState.Loaded
        // 252 & 253 both start at 10:00, tie broken by title: "MCP Security" < "Modern Java"; break last.
        assertEquals(listOf(253, 252, 44), state.sessions.map { it.id })
    }

    @Test
    fun `hall filter keeps shared slots and own hall, drops other hall`() {
        val state = buildAgendaState(loaded(), jun3, HallFilter.Only("Hall A")) as AgendaUiState.Loaded
        val ids = state.sessions.map { it.id }
        assertTrue("Hall A talk present", 252 in ids)
        assertTrue("shared break present", 44 in ids)
        assertTrue("Hall B talk dropped", 253 !in ids)
    }

    @Test
    fun `sessions are ordered by start time then title`() {
        val state = buildAgendaState(loaded(), jun3, HallFilter.All) as AgendaUiState.Loaded
        // 252 & 253 start at 10:00 (sorted by title: Modern < MCP? "MCP" < "Modern"), break at 11:00.
        assertEquals(listOf("MCP Security", "Modern Java", "Break"), state.sessions.map { it.title })
    }

    @Test
    fun `time range is zero-padded`() {
        val early = session(1, startHour = 8, startMinute = 0, endHour = 9, endMinute = 30)
        assertEquals("08:00–09:30", formatTimeRange(early))
    }

    @Test
    fun `day tab is weekday, month and day`() {
        assertEquals("Wed, Jun 3", formatDayTab(jun3))
        assertEquals("Thu, Jun 4", formatDayTab(jun4))
    }

    @Test
    fun `hall filter labels`() {
        assertEquals("All", HallFilter.All.label)
        assertEquals("Hall A", HallFilter.Only("Hall A").label)
    }

    @Test
    fun `favorite ids are passed through to loaded state`() {
        val state = buildAgendaState(loaded(), jun3, HallFilter.All, favoriteIds = setOf(252)) as AgendaUiState.Loaded
        assertEquals(setOf(252), state.favoriteIds)
    }

    @Test
    fun `favorites-only keeps only favorited sessions on the day`() {
        val state = buildAgendaState(
            loaded(), jun3, HallFilter.All,
            favoriteIds = setOf(252), showFavoritesOnly = true,
        ) as AgendaUiState.Loaded
        assertEquals(listOf(252), state.sessions.map { it.id })
        assertTrue(state.showFavoritesOnly)
    }

    @Test
    fun `favorites-only with no favorites yields empty session list`() {
        val state = buildAgendaState(
            loaded(), jun3, HallFilter.All,
            favoriteIds = emptySet(), showFavoritesOnly = true,
        ) as AgendaUiState.Loaded
        assertTrue(state.sessions.isEmpty())
    }

    @Test
    fun `without now there is no phase and day defaults to first`() {
        val state = buildAgendaState(loaded(), null, HallFilter.All) as AgendaUiState.Loaded
        assertEquals(null, state.phase)
        assertEquals(jun3, state.selectedDay)
    }

    @Test
    fun `ongoing conference defaults selected day to today`() {
        val now = LocalDateTime(2026, 6, 4, 10, 30)
        val state = buildAgendaState(loaded(), null, HallFilter.All, now = now) as AgendaUiState.Loaded
        assertEquals(ConferencePhase.Ongoing, state.phase)
        assertEquals(jun4, state.selectedDay)
    }

    @Test
    fun `requested day overrides today while ongoing`() {
        val now = LocalDateTime(2026, 6, 4, 10, 30)
        val state = buildAgendaState(loaded(), jun3, HallFilter.All, now = now) as AgendaUiState.Loaded
        assertEquals(jun3, state.selectedDay)
    }

    @Test
    fun `before start defaults to first day and exposes countdown`() {
        val now = LocalDateTime(2026, 6, 1, 9, 0)
        val state = buildAgendaState(loaded(), null, HallFilter.All, now = now) as AgendaUiState.Loaded
        assertEquals(ConferencePhase.BeforeStart(2), state.phase)
        assertEquals(jun3, state.selectedDay)
    }

    @Test
    fun `ended conference defaults to first day`() {
        val now = LocalDateTime(2026, 6, 9, 9, 0)
        val state = buildAgendaState(loaded(), null, HallFilter.All, now = now) as AgendaUiState.Loaded
        assertEquals(ConferencePhase.Ended, state.phase)
        assertEquals(jun3, state.selectedDay)
    }
}
