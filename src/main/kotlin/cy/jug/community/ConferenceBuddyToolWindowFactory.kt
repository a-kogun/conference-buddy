package cy.jug.community

import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory
import cy.jug.community.data.ConferenceCatalog
import cy.jug.community.data.ConferenceRepository
import cy.jug.community.data.FavoritesService
import cy.jug.community.data.scrape.JPrimeScraper
import cy.jug.community.ui.ConferenceBuddyApp
import cy.jug.community.ui.agenda.AgendaViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.jetbrains.jewel.bridge.JewelComposePanel

/**
 * Hosts the jPrime Companion UI (Compose for Desktop, themed via Jewel) inside an IDE tool window.
 *
 * Each tool window gets its own [AgendaViewModel] over the shared application-level
 * [ConferenceRepository]. The view model's coroutine scope is cancelled when the tool window closes.
 *
 * Implements [DumbAware] because the UI relies only on network/scraping and bundled data, not on
 * indexes — so the tool window is usable immediately and never waits for project indexing.
 */
class ConferenceBuddyToolWindowFactory : ToolWindowFactory, DumbAware {
    override fun shouldBeAvailable(project: Project) = true

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        Disposer.register(toolWindow.disposable) { scope.cancel() }

        val catalog = ConferenceCatalog.getInstance()
        val viewModel = AgendaViewModel(
            scope = scope,
            repository = ConferenceRepository.getInstance(),
            favorites = FavoritesService.getInstance(),
            scraper = JPrimeScraper.getInstance(),
            catalog = catalog,
        )
        val panel = JewelComposePanel { ConferenceBuddyApp(viewModel, catalog) }

        val content = ContentFactory.getInstance().createContent(panel, null, false)
        toolWindow.contentManager.addContent(content)
    }
}
