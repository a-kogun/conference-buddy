package cy.jug.community.data.scrape

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionLinksParseTest {

    private fun fixture(name: String): String =
        javaClass.getResourceAsStream("/fixtures/$name")!!.bufferedReader().readText()

    @Test
    fun `parses speaker socials, profiles and recordings from a real agenda page`() {
        val links = parseSessionLinks(fixture("agenda-252.html"))

        val socialUrls = links.speakerSocials.map { it.url }
        assertTrue("piotr's X", socialUrls.any { it.contains("x.com/piotrprz") })
        assertTrue("marit's X", socialUrls.any { it.contains("x.com/MaritvanDijk77") })
        assertTrue("X handles labelled", links.speakerSocials.all { it.label.startsWith("@") || it.label == "LinkedIn" })

        val profileUrls = links.speakerProfiles.map { it.url }
        assertTrue("speaker 603 profile", profileUrls.any { it.endsWith("/speaker/603") })
        assertTrue("speaker 678 profile", profileUrls.any { it.endsWith("/speaker/678") })

        assertTrue("recordings on BulgarianJUG channel", links.recordingsUrl?.contains("BulgarianJUG") == true)

        // This talk has no published slides/source — materials stay empty rather than fabricated.
        assertTrue(links.materials.isEmpty())
    }

    @Test
    fun `extracts slides and source links when present`() {
        val html = """
            <html><body><div class="post-content">
              <a href="https://speakerdeck.com/foo/bar">Slides</a>
              <a href="https://github.com/foo/bar">Code</a>
              <a href="https://youtu.be/abc123">Recording</a>
              <a href="https://www.linkedin.com/in/foo">LinkedIn</a>
            </div></body></html>
        """.trimIndent()

        val links = parseSessionLinks(html)
        assertEquals(setOf(LinkKind.SLIDES, LinkKind.SOURCE), links.materials.map { it.kind }.toSet())
        assertEquals("https://youtu.be/abc123", links.recordingsUrl)
        assertTrue(links.speakerSocials.any { it.label == "LinkedIn" })
    }

    @Test
    fun `empty page yields empty links`() {
        val links = parseSessionLinks("<html><body></body></html>")
        assertTrue(links.isEmpty)
    }

    @Test
    fun `example materials fill in when none are published`() {
        val filled = SessionLinks.EMPTY.withExampleMaterialsFallback()
        assertEquals(EXAMPLE_MATERIALS, filled.materials)
        assertTrue("examples flagged", filled.materials.all { it.isExample })
    }

    @Test
    fun `real materials are kept and not replaced by examples`() {
        val real = SessionLinks(materials = listOf(Link("Slides", "https://speakerdeck.com/x", LinkKind.SLIDES)))
        assertEquals(real, real.withExampleMaterialsFallback())
    }
}
