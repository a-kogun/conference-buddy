package cy.jug.community.ui.agenda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cy.jug.community.data.scrape.Link
import cy.jug.community.data.scrape.SessionLinks
import cy.jug.community.domain.Session
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.OutlinedButton
import org.jetbrains.jewel.ui.component.Text

/** Detail view for a session: title, time/hall, speaker, abstract, favorite toggle, and links. */
@Composable
fun SessionDetailScreen(
    session: Session,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    loadLinks: suspend (Int) -> SessionLinks,
    onOpenUrl: (String) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(onClick = onBack) { Text("← Back to agenda") }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StarToggle(isFavorite = isFavorite, onToggle = onToggleFavorite)
            Text(
                text = session.title,
                fontWeight = FontWeight.Bold,
                fontSize = JewelTheme.defaultTextStyle.fontSize * 1.3f,
            )
        }
        Text(
            text = "${formatTimeRange(session)}  ·  ${session.halls.joinToString()}",
            color = JewelTheme.globalColors.text.info,
        )
        session.speakerLine?.let { Text(text = it, fontWeight = FontWeight.SemiBold) }
        session.description?.let { Text(text = it) }

        LinksSection(sessionId = session.id, loadLinks = loadLinks, onOpenUrl = onOpenUrl)
    }
}

@Composable
private fun LinksSection(
    sessionId: Int,
    loadLinks: suspend (Int) -> SessionLinks,
    onOpenUrl: (String) -> Unit,
) {
    val links by produceState(SessionLinks.EMPTY, sessionId) {
        value = runCatching { loadLinks(sessionId) }.getOrDefault(SessionLinks.EMPTY)
    }
    if (links.isEmpty) return

    Text(text = "Links", fontWeight = FontWeight.Bold)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        links.materials.forEach { LinkButton(it, onOpenUrl) }
        links.recordingsUrl?.let { OutlinedButton(onClick = { onOpenUrl(it) }) { Text("Recordings") } }
        links.speakerSocials.forEach { LinkButton(it, onOpenUrl) }
        links.speakerProfiles.forEach { LinkButton(it, onOpenUrl) }
    }
}

@Composable
private fun LinkButton(link: Link, onOpenUrl: (String) -> Unit) {
    OutlinedButton(onClick = { onOpenUrl(link.url) }) {
        Text(
            text = link.label,
            color = if (link.isExample) JewelTheme.globalColors.text.info else JewelTheme.defaultTextStyle.color,
        )
    }
}
