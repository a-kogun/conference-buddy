package cy.jug.community.data.scrape

import org.jsoup.Jsoup

/** Kind of an external link surfaced for a session. */
enum class LinkKind { SLIDES, SOURCE, VIDEO, SOCIAL, PROFILE }

/** [isExample] marks fixed placeholder links shown when real materials aren't published yet. */
data class Link(val label: String, val url: String, val kind: LinkKind, val isExample: Boolean = false)

/**
 * Links scraped from a session's `/agenda/{id}` page. jPrime publishes no per-talk materials feed,
 * so most talks only expose speaker socials/profiles plus the shared recordings channel; slides and
 * source links are picked up when present (future-proof).
 */
data class SessionLinks(
    val materials: List<Link> = emptyList(),
    val recordingsUrl: String? = null,
    val speakerSocials: List<Link> = emptyList(),
    val speakerProfiles: List<Link> = emptyList(),
) {
    val isEmpty: Boolean
        get() = materials.isEmpty() && recordingsUrl == null && speakerSocials.isEmpty() && speakerProfiles.isEmpty()

    companion object {
        val EMPTY = SessionLinks()
    }
}

/**
 * Fixed example materials shown when a talk has none published yet. jPrime exposes no per-talk
 * materials feed today; these placeholders demonstrate the feature and are flagged [Link.isExample]
 * so the UI can label them clearly. Replace with real links once the API/page provides them.
 */
val EXAMPLE_MATERIALS: List<Link> = listOf(
    Link("Slides (example)", "https://speakerdeck.com", LinkKind.SLIDES, isExample = true),
    Link("Source code (example)", "https://github.com/jprime", LinkKind.SOURCE, isExample = true),
)

/** Returns the links as-is, or fills in [EXAMPLE_MATERIALS] when no real materials were found. */
fun SessionLinks.withExampleMaterialsFallback(): SessionLinks =
    if (materials.isNotEmpty()) this else copy(materials = EXAMPLE_MATERIALS)

private val SPEAKER_IMAGE = Regex("""/image/speaker/(\d+)""")
private val X_HANDLE = Regex("""(?:x\.com|twitter\.com)/([^/?#"]+)""", RegexOption.IGNORE_CASE)

/**
 * Parses materials, speaker socials/profiles, and the recordings link from an `/agenda/{id}` page.
 * Pure: takes raw HTML and the site [baseUrl] used to absolutize relative links.
 */
fun parseSessionLinks(html: String, baseUrl: String = "https://jprime.io"): SessionLinks {
    val doc = Jsoup.parse(html, baseUrl)
    val urls = doc.select("a[href]")
        .map { it.absUrl("href").ifBlank { it.attr("href") } }
        .filter { it.isNotBlank() }
        .distinct()

    val materials = mutableListOf<Link>()
    val socials = mutableListOf<Link>()
    var recordings: String? = null

    for (url in urls) {
        val low = url.lowercase()
        when {
            "slideshare" in low || "speakerdeck" in low || low.endsWith(".pdf") ||
                "docs.google" in low || "drive.google" in low ->
                materials += Link("Slides", url, LinkKind.SLIDES)
            "github.com" in low ->
                materials += Link("Source code", url, LinkKind.SOURCE)
            "youtube.com" in low || "youtu.be" in low ->
                recordings = recordings ?: url
            "x.com" in low || "twitter.com" in low ->
                socials += Link(xHandle(url) ?: "X", url, LinkKind.SOCIAL)
            "linkedin.com" in low ->
                socials += Link("LinkedIn", url, LinkKind.SOCIAL)
        }
    }

    val profiles = SPEAKER_IMAGE.findAll(html).map { it.groupValues[1] }.distinct()
        .map { Link("Speaker profile", "$baseUrl/speaker/$it", LinkKind.PROFILE) }
        .toList()

    return SessionLinks(
        materials = materials.distinctBy { it.url },
        recordingsUrl = recordings,
        speakerSocials = socials.distinctBy { it.url },
        speakerProfiles = profiles,
    )
}

private fun xHandle(url: String): String? =
    X_HANDLE.find(url)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }?.let { "@$it" }
