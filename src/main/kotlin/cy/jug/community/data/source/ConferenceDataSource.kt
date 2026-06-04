package cy.jug.community.data.source

import cy.jug.community.data.api.JPrimeApiClient
import cy.jug.community.data.mergeSessions
import cy.jug.community.domain.Conference
import cy.jug.community.domain.ConferenceSource
import cy.jug.community.domain.Session

/** Loads a conference's schedule, regardless of where the data lives (live API vs bundled sample). */
interface ConferenceDataSource {
    suspend fun loadSessions(): List<Session>
}

/** Live jPrime schedule via the public `/pwa` endpoint, merged across halls. */
class JPrimePwaDataSource(private val api: JPrimeApiClient = JPrimeApiClient()) : ConferenceDataSource {
    override suspend fun loadSessions(): List<Session> =
        mergeSessions(JPrimeApiClient.HALLS.flatMap { api.fetchSessionsByHall(it) })
}

/** Curated bundled sample; used for conferences without a live API. */
class BundledDataSource(private val datasetKey: String) : ConferenceDataSource {
    override suspend fun loadSessions(): List<Session> = SampleConferences.sessions(datasetKey)
}

/** Picks the right data source for a conference's [ConferenceSource]. */
fun conferenceDataSource(conference: Conference): ConferenceDataSource = when (val source = conference.source) {
    ConferenceSource.JPrimeLive -> JPrimePwaDataSource()
    is ConferenceSource.Bundled -> BundledDataSource(source.datasetKey)
    // Live landing-page scraping is deferred; fall back to a curated sample keyed by the conference.
    is ConferenceSource.Landing -> BundledDataSource(conference.id)
}
