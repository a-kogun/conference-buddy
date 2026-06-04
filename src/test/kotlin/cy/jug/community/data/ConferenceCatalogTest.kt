package cy.jug.community.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConferenceCatalogTest {

    @Test
    fun `recognizes jPrime links`() {
        assertEquals("jprime-2026", conferenceIdFromLink("https://jprime.io/agenda"))
        assertEquals("jprime-2026", conferenceIdFromLink("HTTPS://JPRIME.IO/"))
    }

    @Test
    fun `recognizes IntelliJ IDEA Conf links`() {
        assertEquals("idea-conf-2026", conferenceIdFromLink("https://lp.jetbrains.com/intellij-idea-conf-2026"))
    }

    @Test
    fun `unknown links are not recognized`() {
        assertNull(conferenceIdFromLink("https://example.com/some-conf"))
        assertNull(conferenceIdFromLink(""))
    }

    @Test
    fun `built-ins cover the three launch conferences`() {
        val ids = ConferenceCatalog.BUILT_INS.map { it.id }
        assertEquals(listOf("jprime-2026", "jprime-2025", "idea-conf-2026"), ids)
    }
}
