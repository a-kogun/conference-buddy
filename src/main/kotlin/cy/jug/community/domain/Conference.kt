package cy.jug.community.domain

import kotlinx.datetime.LocalDate

/** Where a conference's schedule data comes from. */
sealed interface ConferenceSource {
    /** Live jPrime data via the public `/pwa` endpoint. */
    data object JPrimeLive : ConferenceSource

    /** A bundled, curated sample dataset (no live API yet). */
    data class Bundled(val datasetKey: String) : ConferenceSource

    /** A conference landing page; live scraping is deferred, so it currently uses a bundled sample. */
    data class Landing(val url: String) : ConferenceSource
}

/** A conference the user can browse in Conference Buddy. */
data class Conference(
    val id: String,
    val name: String,
    val location: String?,
    val source: ConferenceSource,
    val start: LocalDate,
    val end: LocalDate,
    val builtIn: Boolean = true,
)
