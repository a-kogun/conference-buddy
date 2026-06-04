package cy.jug.community.data.source

import cy.jug.community.domain.Session
import kotlinx.datetime.LocalDateTime

/**
 * Curated, bundled sample schedules for conferences without a live API yet. Marked as examples in
 * the UI. jPrime 2025 demonstrates a past conference; IntelliJ IDEA Conf 2026 uses real session
 * titles/speakers read from the public landing page (full live scraping of that page is deferred).
 */
object SampleConferences {

    const val JPRIME_2025 = "jprime-2025"
    const val IDEA_CONF_2026 = "idea-conf-2026"

    fun sessions(datasetKey: String): List<Session> = when (datasetKey) {
        JPRIME_2025 -> jPrime2025()
        IDEA_CONF_2026 -> ideaConf2026()
        else -> emptyList()
    }

    // Past conference: June 5–6, 2025.
    private fun jPrime2025(): List<Session> = listOf(
        talk(2501, "Opening Keynote", 2025, 6, 5, 9, 30, 10, 15, "Hall A", "jPrime Team"),
        talk(2502, "Project Loom in Production", 2025, 6, 5, 10, 30, 11, 20, "Hall A", "Venkat Subramaniam"),
        talk(2503, "Kotlin Coroutines Deep Dive", 2025, 6, 5, 10, 30, 11, 20, "Hall B", "Roman Elizarov"),
        talk(2504, "Spring Boot 3 Patterns", 2025, 6, 6, 11, 30, 12, 20, "Hall A", "Josh Long"),
        talk(2505, "Observability with OpenTelemetry", 2025, 6, 6, 11, 30, 12, 20, "Hall B", "Jonatan Ivanov"),
    )

    // Upcoming sample (date chosen to demonstrate the countdown); titles/speakers from the landing.
    private fun ideaConf2026(): List<Session> = listOf(
        talk(2601, "Polyglot GraalVM", 2026, 6, 20, 16, 0, 16, 40, "Online", "Oleg Šelajev", coSpeaker = "Thomas Wuerthinger"),
        talk(2602, "Accelerating Maven Builds: From a Snail's Pace to Rocket Speed", 2026, 6, 20, 16, 45, 17, 25, "Online", "Maarten Mulders"),
        talk(2603, "Spec-Driven Development With AI Agents", 2026, 6, 20, 17, 30, 18, 10, "Online", "Anton Arhipov"),
        talk(2604, "Safeguarding YOLO Developer Workflows With Docker", 2026, 6, 20, 18, 15, 18, 55, "Online", "Ana-Maria Mihalceanu"),
    )

    @Suppress("LongParameterList")
    private fun talk(
        id: Int,
        title: String,
        year: Int, month: Int, day: Int,
        startH: Int, startM: Int, endH: Int, endM: Int,
        hall: String,
        speaker: String,
        coSpeaker: String? = null,
    ): Session = Session(
        id = id,
        title = title,
        start = LocalDateTime(year, month, day, startH, startM),
        end = LocalDateTime(year, month, day, endH, endM),
        halls = setOf(hall),
        speaker = speaker,
        coSpeaker = coSpeaker,
        description = "Example session data — full schedule will load once this conference's API is available.",
    )
}
