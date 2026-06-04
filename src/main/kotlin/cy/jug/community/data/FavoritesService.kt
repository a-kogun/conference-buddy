package cy.jug.community.data

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.util.xmlb.annotations.XCollection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stores the user's preference list (favorite session ids) per conference, plus reminder settings.
 * Persisted globally as flat "conferenceId:sessionId" keys, which serialize reliably as a string set.
 * Exposes [allFavorites] as a [StateFlow] so the Compose UI recomposes when the list changes.
 */
@Service(Service.Level.APP)
@State(name = "ConferenceBuddyFavorites", storages = [Storage("conferenceBuddyFavorites.xml")])
class FavoritesService : PersistentStateComponent<FavoritesService.State> {

    class State {
        @XCollection(style = XCollection.Style.v2)
        var favoriteKeys: MutableSet<String> = mutableSetOf()
        var reminderLeadMinutes: Int = DEFAULT_LEAD_MINUTES
        var remindersEnabled: Boolean = true
    }

    private var state = State()

    private val _allFavorites = MutableStateFlow<Map<String, Set<Int>>>(emptyMap())
    /** Favorite session ids grouped by conference id. */
    val allFavorites: StateFlow<Map<String, Set<Int>>> = _allFavorites.asStateFlow()

    val reminderLeadMinutes: Int get() = state.reminderLeadMinutes
    val remindersEnabled: Boolean get() = state.remindersEnabled

    override fun getState(): State = state

    override fun loadState(loaded: State) {
        state = loaded
        recompute()
    }

    fun favoritesFor(conferenceId: String): Set<Int> = _allFavorites.value[conferenceId].orEmpty()

    fun isFavorite(conferenceId: String, sessionId: Int): Boolean = key(conferenceId, sessionId) in state.favoriteKeys

    /** Adds the session if absent, removes it if present. Returns the new favorite status. */
    fun toggle(conferenceId: String, sessionId: Int): Boolean {
        val k = key(conferenceId, sessionId)
        val added = state.favoriteKeys.add(k)
        if (!added) state.favoriteKeys.remove(k)
        recompute()
        return added
    }

    private fun recompute() {
        _allFavorites.value = state.favoriteKeys
            .mapNotNull { parse(it) }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, ids) -> ids.toSet() }
    }

    private fun key(conferenceId: String, sessionId: Int): String = "$conferenceId:$sessionId"

    private fun parse(key: String): Pair<String, Int>? {
        val separator = key.lastIndexOf(':')
        if (separator <= 0) return null
        val id = key.substring(separator + 1).toIntOrNull() ?: return null
        return key.substring(0, separator) to id
    }

    companion object {
        const val DEFAULT_LEAD_MINUTES: Int = 10

        fun getInstance(): FavoritesService = service()
    }
}
