package cy.jug.community.data

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import cy.jug.community.data.source.SampleConferences
import cy.jug.community.domain.Conference
import cy.jug.community.domain.ConferenceSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Result of trying to add a conference from an organizer link. */
sealed interface AddByLinkResult {
    data class Recognized(val conference: Conference) : AddByLinkResult
    data object Unsupported : AddByLinkResult
}

/**
 * The list of conferences Conference Buddy can show and which one is selected (persisted).
 *
 * Built-ins ship with the plugin: jPrime 2026 (live), jPrime 2025 (past sample), IntelliJ IDEA
 * Conf 2026 (landing sample). "Add by link" recognizes only known organizer links for now.
 */
@Service(Service.Level.APP)
@State(name = "ConferenceBuddyCatalog", storages = [Storage("conferenceBuddy.xml")])
class ConferenceCatalog : PersistentStateComponent<ConferenceCatalog.State> {

    class State {
        var selectedId: String? = null
    }

    private var state = State()

    private val _conferences = MutableStateFlow(BUILT_INS)
    val conferences: StateFlow<List<Conference>> = _conferences.asStateFlow()

    private val _selectedId = MutableStateFlow<String?>(null)
    val selectedId: StateFlow<String?> = _selectedId.asStateFlow()

    override fun getState(): State = state

    override fun loadState(loaded: State) {
        state = loaded
        _selectedId.value = loaded.selectedId?.takeIf { id -> BUILT_INS.any { it.id == id } }
    }

    fun selected(): Conference? = _conferences.value.firstOrNull { it.id == _selectedId.value }

    fun select(conferenceId: String) {
        if (_conferences.value.any { it.id == conferenceId }) {
            state.selectedId = conferenceId
            _selectedId.value = conferenceId
        }
    }

    /** Clears the selection, returning the user to the conference picker. */
    fun clearSelection() {
        state.selectedId = null
        _selectedId.value = null
    }

    fun addByLink(url: String): AddByLinkResult {
        val id = conferenceIdFromLink(url) ?: return AddByLinkResult.Unsupported
        val conference = _conferences.value.first { it.id == id }
        select(id)
        return AddByLinkResult.Recognized(conference)
    }

    companion object {
        val BUILT_INS: List<Conference> = listOf(
            Conference(
                "jprime-2026", "jPrime 2026", "Sofia, Bulgaria", ConferenceSource.JPrimeLive,
                start = LocalDate(2026, 6, 3), end = LocalDate(2026, 6, 4),
            ),
            Conference(
                "jprime-2025", "jPrime 2025", "Sofia, Bulgaria", ConferenceSource.Bundled(SampleConferences.JPRIME_2025),
                start = LocalDate(2025, 6, 5), end = LocalDate(2025, 6, 6),
            ),
            Conference(
                "idea-conf-2026", "IntelliJ IDEA Conf 2026", "Online",
                ConferenceSource.Landing("https://lp.jetbrains.com/intellij-idea-conf-2026"),
                start = LocalDate(2026, 6, 20), end = LocalDate(2026, 6, 20),
            ),
        )

        fun getInstance(): ConferenceCatalog = service()
    }
}

/** Maps a known organizer link to a built-in conference id, or null if the link isn't recognized. */
fun conferenceIdFromLink(url: String): String? {
    val u = url.trim().lowercase()
    return when {
        "jprime.io" in u -> "jprime-2026"
        "intellij-idea-conf" in u -> "idea-conf-2026"
        else -> null
    }
}
