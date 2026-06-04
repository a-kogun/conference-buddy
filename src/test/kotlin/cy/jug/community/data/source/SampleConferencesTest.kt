package cy.jug.community.data.source

import org.junit.Assert.assertTrue
import org.junit.Test

class SampleConferencesTest {

    @Test
    fun `jPrime 2025 sample has sessions with speakers`() {
        val sessions = SampleConferences.sessions(SampleConferences.JPRIME_2025)
        assertTrue(sessions.isNotEmpty())
        assertTrue(sessions.all { it.speaker != null })
    }

    @Test
    fun `IDEA Conf 2026 sample uses real landing titles`() {
        val titles = SampleConferences.sessions(SampleConferences.IDEA_CONF_2026).map { it.title }
        assertTrue("Polyglot GraalVM" in titles)
    }

    @Test
    fun `unknown dataset yields no sessions`() {
        assertTrue(SampleConferences.sessions("nope").isEmpty())
    }
}
