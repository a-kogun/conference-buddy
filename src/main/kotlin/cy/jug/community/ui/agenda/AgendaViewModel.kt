package cy.jug.community.ui.agenda

import cy.jug.community.data.ConferenceCatalog
import cy.jug.community.data.ConferenceRepository
import cy.jug.community.data.FavoritesService
import cy.jug.community.data.scrape.JPrimeScraper
import cy.jug.community.data.scrape.SessionLinks
import cy.jug.community.data.scrape.withExampleMaterialsFallback
import cy.jug.community.domain.ConferenceSource
import cy.jug.community.domain.ConferenceState
import cy.jug.community.domain.Session
import cy.jug.community.reminders.CONFERENCE_ZONE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime

/**
 * Holds the agenda screen's selections (day, hall, favorites-only) and projects them — together with
 * the selected conference's [ConferenceRepository] state, its favorites, and a ticking clock — into
 * an [AgendaUiState]. All derivation lives in the pure [buildAgendaState]; this wires flows/intents.
 *
 * Favorites, conflicts, and links are scoped to the currently selected conference.
 */
class AgendaViewModel(
    scope: CoroutineScope,
    private val repository: ConferenceRepository,
    private val favorites: FavoritesService,
    private val scraper: JPrimeScraper,
    private val catalog: ConferenceCatalog,
) {
    private data class Selections(
        val day: LocalDate? = null,
        val hall: HallFilter = HallFilter.All,
        val favoritesOnly: Boolean = false,
    )

    private val selections = MutableStateFlow(Selections())

    private val _conflict = MutableStateFlow<ConflictPrompt?>(null)
    /** Non-null while a favorite add overlaps existing favorites and awaits the user's choice. */
    val conflict: StateFlow<ConflictPrompt?> = _conflict.asStateFlow()

    /** Favorites for the currently selected conference. */
    private val currentFavorites: Flow<Set<Int>> =
        combine(catalog.selectedId, favorites.allFavorites) { id, all -> id?.let { all[it] }.orEmpty() }

    private val clock = flow {
        while (true) {
            emit(Clock.System.now().toLocalDateTime(CONFERENCE_ZONE))
            delay(CLOCK_TICK_MS)
        }
    }

    val state: StateFlow<AgendaUiState> =
        combine(repository.state, selections, currentFavorites, clock) { conference, sel, favoriteIds, now ->
            buildAgendaState(conference, sel.day, sel.hall, favoriteIds, sel.favoritesOnly, now)
        }.stateIn(scope, SharingStarted.Eagerly, AgendaUiState.Loading)

    fun selectDay(day: LocalDate) = selections.update { it.copy(day = day) }

    fun selectHall(filter: HallFilter) = selections.update { it.copy(hall = filter) }

    fun setFavoritesOnly(enabled: Boolean) = selections.update { it.copy(favoritesOnly = enabled) }

    /**
     * Removing a favorite is unconditional. Adding one checks for time overlaps with existing
     * favorites: if any, it raises a [conflict] for the user to resolve instead of adding silently.
     */
    fun toggleFavorite(session: Session) {
        val conferenceId = catalog.selectedId.value ?: return
        if (favorites.isFavorite(conferenceId, session.id)) {
            favorites.toggle(conferenceId, session.id)
            return
        }
        val allSessions = (repository.state.value as? ConferenceState.Loaded)?.sessions.orEmpty()
        val favoriteSessions = allSessions.filter { favorites.isFavorite(conferenceId, it.id) }
        val conflicts = findConflicts(session, favoriteSessions)
        if (conflicts.isEmpty()) {
            favorites.toggle(conferenceId, session.id)
        } else {
            _conflict.value = ConflictPrompt(session, conflicts)
        }
    }

    /** Resolves a pending [conflict]: [replace] swaps out the overlapping favorites; otherwise nothing changes. */
    fun resolveConflict(replace: Boolean) {
        val conferenceId = catalog.selectedId.value
        val prompt = _conflict.value
        if (replace && conferenceId != null && prompt != null) {
            prompt.conflicts.forEach { favorites.toggle(conferenceId, it.id) } // each is a favorite → removed
            favorites.toggle(conferenceId, prompt.candidate.id)                // add the new one
        }
        _conflict.value = null
    }

    /** Live jPrime sessions are scraped for links; other conferences show example materials. */
    suspend fun loadLinks(sessionId: Int): SessionLinks =
        if (catalog.selected()?.source is ConferenceSource.JPrimeLive) {
            scraper.sessionLinks(sessionId)
        } else {
            SessionLinks.EMPTY.withExampleMaterialsFallback()
        }

    fun retry() {
        repository.refresh()
    }

    private companion object {
        const val CLOCK_TICK_MS = 60_000L
    }
}

/** The conference timezone's current wall-clock time; handy outside the view model too. */
fun currentConferenceTime(): LocalDateTime = Clock.System.now().toLocalDateTime(CONFERENCE_ZONE)
