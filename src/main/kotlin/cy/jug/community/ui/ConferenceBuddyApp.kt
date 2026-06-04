package cy.jug.community.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.intellij.ide.BrowserUtil
import com.intellij.openapi.ui.Messages
import cy.jug.community.data.AddByLinkResult
import cy.jug.community.data.ConferenceCatalog
import cy.jug.community.domain.Session
import cy.jug.community.ui.agenda.AgendaScreen
import cy.jug.community.ui.agenda.AgendaUiState
import cy.jug.community.ui.agenda.AgendaViewModel
import cy.jug.community.ui.agenda.ConflictScreen
import cy.jug.community.ui.agenda.SessionDetailScreen
import cy.jug.community.ui.conferences.ConferencePickerScreen
import cy.jug.community.ui.venue.VenueScreen
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.OutlinedButton
import org.jetbrains.jewel.ui.component.Text

private enum class Destination { AGENDA, VENUE }

/**
 * Root of the Conference Buddy UI: pick a conference first, then browse its Agenda/Venue, with
 * session detail shown over the agenda when a session is tapped.
 */
@Composable
fun ConferenceBuddyApp(viewModel: AgendaViewModel, catalog: ConferenceCatalog) {
    val selectedId by catalog.selectedId.collectAsState()
    val conferences by catalog.conferences.collectAsState()

    if (selectedId == null) {
        ConferencePickerScreen(
            conferences = conferences,
            onSelect = { catalog.select(it) },
            onAddByLink = { promptAddByLink(catalog) },
        )
        return
    }

    ConferenceContent(
        viewModel = viewModel,
        conferenceName = conferences.firstOrNull { it.id == selectedId }?.name ?: "Conference",
        onChangeConference = { catalog.clearSelection() },
    )
}

@Composable
private fun ConferenceContent(
    viewModel: AgendaViewModel,
    conferenceName: String,
    onChangeConference: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val conflict by viewModel.conflict.collectAsState()
    var selected by remember { mutableStateOf<Session?>(null) }
    var destination by remember { mutableStateOf(Destination.AGENDA) }

    val favoriteIds = (state as? AgendaUiState.Loaded)?.favoriteIds ?: emptySet()
    val openUrl: (String) -> Unit = { BrowserUtil.browse(it) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NavChip(conferenceName, selected = false) {
                selected = null
                onChangeConference()
            }
            NavChip("Agenda", destination == Destination.AGENDA && selected == null) {
                destination = Destination.AGENDA
                selected = null
            }
            NavChip("Venue", destination == Destination.VENUE && selected == null) {
                destination = Destination.VENUE
                selected = null
            }
        }

        val pendingConflict = conflict
        when {
            pendingConflict != null -> ConflictScreen(
                prompt = pendingConflict,
                onReplace = { viewModel.resolveConflict(replace = true) },
                onKeepCurrent = { viewModel.resolveConflict(replace = false) },
            )
            selected != null -> SessionDetailScreen(
                session = selected!!,
                isFavorite = selected!!.id in favoriteIds,
                onToggleFavorite = { viewModel.toggleFavorite(selected!!) },
                loadLinks = viewModel::loadLinks,
                onOpenUrl = openUrl,
                onBack = { selected = null },
            )
            destination == Destination.VENUE -> VenueScreen(onOpenUrl = openUrl)
            else -> AgendaScreen(
                state = state,
                onDaySelected = viewModel::selectDay,
                onHallSelected = viewModel::selectHall,
                onFavoritesOnlyChanged = viewModel::setFavoritesOnly,
                onToggleFavorite = viewModel::toggleFavorite,
                onSessionClick = { selected = it },
                onRetry = viewModel::retry,
            )
        }
    }
}

private fun promptAddByLink(catalog: ConferenceCatalog) {
    val url = Messages.showInputDialog(
        "Paste the conference link you received from the organizers:",
        "Add Conference",
        null,
    ) ?: return
    if (catalog.addByLink(url) is AddByLinkResult.Unsupported) {
        Messages.showWarningDialog(
            "That link isn't supported yet. Known conferences: jPrime, IntelliJ IDEA Conf.",
            "Add Conference",
        )
    }
}

@Composable
private fun NavChip(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        DefaultButton(onClick = onClick) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick) { Text(label) }
    }
}
