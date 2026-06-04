package cy.jug.community.data

import cy.jug.community.session
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleDiffTest {

    @Test
    fun `detects added removed and changed sessions`() {
        val old = listOf(
            session(1, title = "Keynote", startHour = 9),
            session(2, title = "Talk B", startHour = 10),
            session(3, title = "Talk C", startHour = 11),
        )
        val new = listOf(
            session(1, title = "Keynote", startHour = 9),       // unchanged
            session(2, title = "Talk B", startHour = 12),       // moved → changed
            session(4, title = "Talk D", startHour = 13),       // added (3 removed)
        )

        val diff = diffSchedules(old, new)
        assertEquals(listOf(4), diff.added.map { it.id })
        assertEquals(listOf(3), diff.removed.map { it.id })
        assertEquals(listOf(2), diff.changed.map { it.id })
        assertTrue(diff.hasChanges)
        assertEquals(3, diff.totalChanges)
    }

    @Test
    fun `identical schedules have no changes`() {
        val sessions = listOf(session(1), session(2))
        val diff = diffSchedules(sessions, sessions)
        assertFalse(diff.hasChanges)
        assertEquals(0, diff.totalChanges)
    }
}
