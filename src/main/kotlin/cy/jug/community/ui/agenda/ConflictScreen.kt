package cy.jug.community.ui.agenda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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

/**
 * Shown when adding a session to the plan overlaps existing favorites. Offers to replace the
 * conflicting favorites with the new pick, or keep the current plan unchanged.
 */
@Composable
fun ConflictScreen(prompt: ConflictPrompt, onReplace: () -> Unit, onKeepCurrent: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Scheduling conflict",
            fontWeight = FontWeight.Bold,
            fontSize = JewelTheme.defaultTextStyle.fontSize * 1.3f,
        )
        Text("“${prompt.candidate.title}” (${formatTimeRange(prompt.candidate)}) overlaps sessions already in your plan:")
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            prompt.conflicts.forEach { conflict ->
                Text("•  ${conflict.title} — ${formatTimeRange(conflict)}", color = JewelTheme.globalColors.text.info)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DefaultButton(onClick = onReplace) { Text("Replace in my plan") }
            OutlinedButton(onClick = onKeepCurrent) { Text("Keep current") }
        }
    }
}
