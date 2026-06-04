package cy.jug.community.ui.venue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.OutlinedButton
import org.jetbrains.jewel.ui.component.Text

/** Venue navigation: location, map, tracks, and the recordings channel. */
@Composable
fun VenueScreen(onOpenUrl: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = Venue.NAME,
            fontWeight = FontWeight.Bold,
            fontSize = JewelTheme.defaultTextStyle.fontSize * 1.3f,
        )
        Text(text = Venue.LOCATION, color = JewelTheme.globalColors.text.info)

        DefaultButton(onClick = { onOpenUrl(Venue.MAP_URL) }) { Text("Open in Google Maps") }
        OutlinedButton(onClick = { onOpenUrl(Venue.VENUE_PAGE_URL) }) { Text("Venue details") }
        OutlinedButton(onClick = { onOpenUrl(Venue.RECORDINGS_URL) }) { Text("Recordings (YouTube)") }

        Text(text = "Tracks", fontWeight = FontWeight.Bold)
        Venue.TRACKS.forEach { track -> Text(text = "•  $track") }
    }
}
