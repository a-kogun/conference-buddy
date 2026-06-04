package cy.jug.community.reminders

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.thisLogger
import cy.jug.community.data.ConferenceCatalog
import cy.jug.community.data.ConferenceRepository
import cy.jug.community.data.FavoritesService
import cy.jug.community.domain.ConferenceState
import cy.jug.community.domain.Session
import cy.jug.community.ui.agenda.formatTimeRange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.toLocalDateTime

private const val NOTIFICATION_GROUP_ID = "Conference Buddy Reminders"
private const val TICK_INTERVAL_MS = 60_000L

/**
 * Polls once a minute and fires an IDE balloon for each favorite session about to start.
 *
 * Each session is reminded about at most once per IDE session (tracked in [notifiedIds]). The
 * decision of *what* is due lives in the pure [dueReminders]; this service only schedules ticks,
 * reads current state, and shows notifications.
 */
@Service(Service.Level.APP)
class SessionReminderService(scope: CoroutineScope) {

    private val notifiedIds = mutableSetOf<Int>()

    init {
        scope.launch {
            while (isActive) {
                runCatching { tick() }.onFailure { thisLogger().warn("Reminder tick failed", it) }
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    /** One reminder pass. Internal so it can be exercised directly in tests if needed. */
    fun tick() {
        val favorites = FavoritesService.getInstance()
        if (!favorites.remindersEnabled) return

        val conferenceId = ConferenceCatalog.getInstance().selectedId.value ?: return
        val loaded = ConferenceRepository.getInstance().state.value as? ConferenceState.Loaded ?: return
        val now = Clock.System.now().toLocalDateTime(CONFERENCE_ZONE)

        val due = dueReminders(
            sessions = loaded.sessions,
            favoriteIds = favorites.favoritesFor(conferenceId),
            now = now,
            leadMinutes = favorites.reminderLeadMinutes,
            alreadyNotified = notifiedIds,
        )
        due.forEach { session ->
            notify(session)
            notifiedIds += session.id
        }
    }

    private fun notify(session: Session) {
        val details = buildString {
            append(formatTimeRange(session))
            append(" · ").append(session.halls.joinToString())
            session.speakerLine?.let { append(" · ").append(it) }
        }
        NotificationGroupManager.getInstance()
            .getNotificationGroup(NOTIFICATION_GROUP_ID)
            .createNotification("Starting soon: ${session.title}", details, NotificationType.INFORMATION)
            .notify(null)
    }
}
