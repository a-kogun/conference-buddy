package cy.jug.community.ui.agenda

import cy.jug.community.session
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteConflictsTest {

    private val candidate = session(100, startHour = 10, endHour = 11) // 10:00–11:00

    @Test
    fun `overlapping favorite is a conflict`() {
        val overlapping = session(1, startHour = 10, startMinute = 30, endHour = 11, endMinute = 30)
        assertTrue(overlaps(candidate, overlapping))
        assertEquals(listOf(1), findConflicts(candidate, listOf(overlapping)).map { it.id })
    }

    @Test
    fun `back-to-back sessions do not conflict`() {
        val after = session(2, startHour = 11, endHour = 12)  // starts exactly when candidate ends
        assertFalse(overlaps(candidate, after))
        assertTrue(findConflicts(candidate, listOf(after)).isEmpty())
    }

    @Test
    fun `same session is never a conflict with itself`() {
        assertTrue(findConflicts(candidate, listOf(candidate)).isEmpty())
    }

    @Test
    fun `picks only overlapping favorites from a mixed list`() {
        val overlapping = session(1, startHour = 10, startMinute = 30, endHour = 11, endMinute = 30)
        val different = session(2, startHour = 14, endHour = 15)
        val conflicts = findConflicts(candidate, listOf(overlapping, different))
        assertEquals(listOf(1), conflicts.map { it.id })
    }
}
