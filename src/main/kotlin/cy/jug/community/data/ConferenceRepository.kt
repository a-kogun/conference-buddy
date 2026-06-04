package cy.jug.community.data

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.thisLogger
import cy.jug.community.data.dto.SessionDto
import cy.jug.community.data.source.conferenceDataSource
import cy.jug.community.domain.ConferenceState
import cy.jug.community.domain.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDateTime
import kotlin.coroutines.cancellation.CancellationException

/**
 * Single source of truth for the currently selected conference's agenda. Reloads whenever the
 * [ConferenceCatalog] selection changes, fetching from that conference's data source (live API or
 * bundled sample), and exposes the result as [state]. Application-level, like the catalog/favorites.
 */
@Service(Service.Level.APP)
class ConferenceRepository(private val scope: CoroutineScope) {

    private val _state = MutableStateFlow<ConferenceState>(ConferenceState.Idle)
    val state: StateFlow<ConferenceState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        scope.launch {
            ConferenceCatalog.getInstance().selectedId.collect { load(it) }
        }
    }

    /** Reloads the currently selected conference. No-op when nothing is selected. */
    fun refresh() = load(ConferenceCatalog.getInstance().selectedId.value)

    private fun load(conferenceId: String?) {
        loadJob?.cancel()
        val conference = conferenceId?.let { id ->
            ConferenceCatalog.getInstance().conferences.value.firstOrNull { it.id == id }
        }
        if (conference == null) {
            _state.value = ConferenceState.Idle
            return
        }
        loadJob = scope.launch {
            _state.value = ConferenceState.Loading
            try {
                val sessions = conferenceDataSource(conference).loadSessions()
                thisLogger().info("Loaded ${sessions.size} sessions for ${conference.name}")
                _state.value = ConferenceState.Loaded(sessions)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                thisLogger().warn("Failed to load agenda for ${conference.name}", e)
                _state.value = ConferenceState.Error(e.message ?: "Failed to load agenda")
            }
        }
    }

    companion object {
        fun getInstance(): ConferenceRepository = service()
    }
}

/**
 * Merges per-hall DTOs into domain [Session]s.
 *
 * Talks have hall-unique ids; shared slots (registration, break, lunch, raffle, opening) repeat
 * the same id across halls. Grouping by id collapses those duplicates while collecting every hall
 * the slot runs in. The richest variant (the one carrying a speaker/description) wins for details.
 * Result is sorted by start time, then title.
 */
internal fun mergeSessions(dtos: List<SessionDto>): List<Session> =
    dtos.groupBy { it.id }
        .map { (id, group) ->
            val primary = group.firstOrNull { !it.lectorName.isNullOrBlank() } ?: group.first()
            Session(
                id = id,
                title = primary.title,
                start = LocalDateTime.parse(primary.startTime),
                end = LocalDateTime.parse(primary.endTime),
                halls = group.mapNotNull { it.hallName?.takeIf(String::isNotBlank) }.toSortedSet(),
                speaker = primary.lectorName?.takeIf(String::isNotBlank),
                coSpeaker = primary.coLectorName?.takeIf(String::isNotBlank),
                description = primary.talkDescription?.takeIf(String::isNotBlank),
            )
        }
        .sortedWith(compareBy({ it.start }, { it.title }))
