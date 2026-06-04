package cy.jug.community.reminders

import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import cy.jug.community.data.ConferenceRepository

/**
 * On project open: loads the agenda and starts the [SessionReminderService] polling loop, so
 * reminders fire even if the user never opens the jPrime tool window. Touching the app-level
 * service triggers its `init`.
 */
class ConferenceBuddyStartupActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
        ConferenceRepository.getInstance().refresh()
        service<SessionReminderService>()
        service<ScheduleWatchService>()
    }
}
