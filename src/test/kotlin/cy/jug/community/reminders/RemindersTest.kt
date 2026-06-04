package cy.jug.community.reminders

import cy.jug.community.session
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class RemindersTest {

    // "Now" is 09:55 on June 3, 2026.
    private val now = LocalDateTime(2026, 6, 3, 9, 55)
    private val lead = 10

    private val soon = session(252, startHour = 10, startMinute = 0)   // +5 min
    private val later = session(253, startHour = 10, startMinute = 15)  // +20 min
    private val past = session(254, startHour = 9, startMinute = 50)    // -5 min

    private fun due(
        sessions: List<cy.jug.community.domain.Session>,
        favorites: Set<Int>,
        notified: Set<Int> = emptySet(),
    ) = dueReminders(sessions, favorites, now, lead, notified).map { it.id }

    @Test
    fun `favorite starting within lead window is due`() {
        assertEquals(listOf(252), due(listOf(soon), favorites = setOf(252)))
    }

    @Test
    fun `favorite outside lead window is not due`() {
        assertEquals(emptyList<Int>(), due(listOf(later), favorites = setOf(253)))
    }

    @Test
    fun `already started favorite is not due`() {
        assertEquals(emptyList<Int>(), due(listOf(past), favorites = setOf(254)))
    }

    @Test
    fun `non-favorite in window is not due`() {
        assertEquals(emptyList<Int>(), due(listOf(soon), favorites = emptySet()))
    }

    @Test
    fun `already notified favorite is skipped`() {
        assertEquals(emptyList<Int>(), due(listOf(soon), favorites = setOf(252), notified = setOf(252)))
    }

    @Test
    fun `start exactly at lead boundary is due`() {
        val boundary = session(300, startHour = 10, startMinute = 5) // +10 min == lead
        assertEquals(listOf(300), due(listOf(boundary), favorites = setOf(300)))
    }

    @Test
    fun `start exactly now is due`() {
        val rightNow = session(301, startHour = 9, startMinute = 55) // 0 min
        assertEquals(listOf(301), due(listOf(rightNow), favorites = setOf(301)))
    }

    @Test
    fun `only favorites within the window are returned among many`() {
        val ids = due(listOf(soon, later, past), favorites = setOf(252, 253, 254))
        assertEquals(listOf(252), ids)
    }
}
