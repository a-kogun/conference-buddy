package cy.jug.community.reminders

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.thisLogger
import cy.jug.community.data.ConferenceRepository
import cy.jug.community.data.ScheduleDiff
import cy.jug.community.data.diffSchedules
import cy.jug.community.domain.ConferenceState
import cy.jug.community.domain.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val NOTIFICATION_GROUP_ID = "Conference Buddy Schedule Updates"
private const val POLL_INTERVAL_MS = 60L * 60L * 1000L // hourly

/**
 * Re-fetches the agenda every hour and notifies when it changed since the last snapshot, so users
 * learn about moved/added/cancelled sessions without re-checking. The first load establishes the
 * baseline silently; only later differences are announced. Diffing lives in pure [diffSchedules].
 */
@Service(Service.Level.APP)
class ScheduleWatchService(scope: CoroutineScope) {

    private var lastSnapshot: List<Session>? = null

    init {
        scope.launch {
            ConferenceRepository.getInstance().state.collect { state ->
                if (state is ConferenceState.Loaded) {
                    val previous = lastSnapshot
                    if (previous != null) {
                        val diff = diffSchedules(previous, state.sessions)
                        if (diff.hasChanges) notifyChanges(diff)
                    }
                    lastSnapshot = state.sessions
                }
            }
        }
        scope.launch {
            while (isActive) {
                delay(POLL_INTERVAL_MS)
                runCatching { ConferenceRepository.getInstance().refresh() }
                    .onFailure { thisLogger().warn("Scheduled agenda refresh failed", it) }
            }
        }
    }

    private fun notifyChanges(diff: ScheduleDiff) {
        val summary = buildList {
            if (diff.added.isNotEmpty()) add("${diff.added.size} new")
            if (diff.changed.isNotEmpty()) add("${diff.changed.size} updated")
            if (diff.removed.isNotEmpty()) add("${diff.removed.size} removed")
        }.joinToString(", ")

        NotificationGroupManager.getInstance()
            .getNotificationGroup(NOTIFICATION_GROUP_ID)
            .createNotification("Conference schedule updated", summary, NotificationType.INFORMATION)
            .notify(null)
    }
}
