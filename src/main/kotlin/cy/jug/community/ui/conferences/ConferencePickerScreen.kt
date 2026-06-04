package cy.jug.community.ui.conferences

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cy.jug.community.domain.Conference
import cy.jug.community.ui.agenda.currentConferenceTime
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.OutlinedButton
import org.jetbrains.jewel.ui.component.Text

/** First screen: pick a conference (chronological, grouped by year), or add one from a link. */
@Composable
fun ConferencePickerScreen(
    conferences: List<Conference>,
    onSelect: (String) -> Unit,
    onAddByLink: () -> Unit,
) {
    val groups = groupConferencesByYear(conferences, currentConferenceTime().date)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Choose a conference",
            fontWeight = FontWeight.Bold,
            fontSize = JewelTheme.defaultTextStyle.fontSize * 1.3f,
        )

        groups.forEach { group ->
            Text(
                text = group.year.toString(),
                fontWeight = FontWeight.Bold,
                color = JewelTheme.globalColors.text.info,
            )
            group.items.forEach { item ->
                ConferenceRow(item) { onSelect(item.conference.id) }
            }
        }

        OutlinedButton(onClick = onAddByLink) { Text("Add conference by link…") }
    }
}

@Composable
private fun ConferenceRow(item: ConferenceListItem, onClick: () -> Unit) {
    val conference = item.conference
    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = conference.name, fontWeight = FontWeight.Bold)
            if (item.isCurrent) Text(text = "● Now", fontWeight = FontWeight.Bold)
        }
        val meta = buildString {
            append(formatConferenceDates(conference.start, conference.end))
            conference.location?.let { append("  ·  ").append(it) }
        }
        Text(text = meta, color = JewelTheme.globalColors.text.info)
    }
}
