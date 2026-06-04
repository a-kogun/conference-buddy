package cy.jug.community.ui.conferences

import cy.jug.community.domain.Conference
import cy.jug.community.domain.ConferenceSource
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConferenceListTest {

    private fun conf(id: String, start: LocalDate, end: LocalDate) =
        Conference(id, id, null, ConferenceSource.Bundled("x"), start, end)

    private val c2025 = conf("c2025", LocalDate(2025, 6, 5), LocalDate(2025, 6, 6))
    private val c2026a = conf("c2026a", LocalDate(2026, 6, 3), LocalDate(2026, 6, 4))
    private val c2026b = conf("c2026b", LocalDate(2026, 6, 20), LocalDate(2026, 6, 20))

    @Test
    fun `groups by year ascending and chronological within year`() {
        val groups = groupConferencesByYear(listOf(c2026b, c2025, c2026a), LocalDate(2026, 6, 4))
        assertEquals(listOf(2025, 2026), groups.map { it.year })
        assertEquals(listOf("c2026a", "c2026b"), groups[1].items.map { it.conference.id })
    }

    @Test
    fun `marks only the conference happening today as current`() {
        val groups = groupConferencesByYear(listOf(c2025, c2026a, c2026b), LocalDate(2026, 6, 4))
        val current = groups.flatMap { it.items }.filter { it.isCurrent }.map { it.conference.id }
        assertEquals(listOf("c2026a"), current)
    }

    @Test
    fun `no conference is current outside any range`() {
        val groups = groupConferencesByYear(listOf(c2025, c2026a, c2026b), LocalDate(2026, 1, 1))
        assertTrue(groups.flatMap { it.items }.none { it.isCurrent })
    }

    @Test
    fun `formats date ranges`() {
        assertEquals("3–4 Jun 2026", formatConferenceDates(LocalDate(2026, 6, 3), LocalDate(2026, 6, 4)))
        assertEquals("20 Jun 2026", formatConferenceDates(LocalDate(2026, 6, 20), LocalDate(2026, 6, 20)))
        assertEquals("30 Jun – 2 Jul 2026", formatConferenceDates(LocalDate(2026, 6, 30), LocalDate(2026, 7, 2)))
        assertFalse(formatConferenceDates(LocalDate(2025, 12, 31), LocalDate(2026, 1, 1)).isEmpty())
    }
}
