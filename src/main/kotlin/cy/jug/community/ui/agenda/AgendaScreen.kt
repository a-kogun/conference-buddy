@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package cy.jug.community.ui.agenda

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cy.jug.community.domain.Session
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.OutlinedButton
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.Tooltip

/** The agenda screen: phase banner, day tabs, hall + favorites filters, the session list, load states. */
@Composable
fun AgendaScreen(
    state: AgendaUiState,
    onDaySelected: (LocalDate) -> Unit,
    onHallSelected: (HallFilter) -> Unit,
    onFavoritesOnlyChanged: (Boolean) -> Unit,
    onToggleFavorite: (Session) -> Unit,
    onSessionClick: (Session) -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (state) {
            AgendaUiState.Loading -> Text("Loading agenda…")
            AgendaUiState.Empty -> Text("No sessions published yet.")
            is AgendaUiState.Error -> {
                Text("Couldn't load the agenda:")
                Text(state.message)
                DefaultButton(onClick = onRetry) { Text("Retry") }
            }
            is AgendaUiState.Loaded ->
                LoadedAgenda(state, onDaySelected, onHallSelected, onFavoritesOnlyChanged, onToggleFavorite, onSessionClick)
        }
    }
}

@Composable
private fun PhaseBanner(phase: ConferencePhase) {
    val text = when (phase) {
        is ConferencePhase.BeforeStart ->
            if (phase.daysUntil == 0) "The conference starts today!"
            else "${phase.daysUntil} ${if (phase.daysUntil == 1) "day" else "days"} until the conference"
        ConferencePhase.Ongoing -> "● Happening now"
        ConferencePhase.Ended -> "This conference has ended — you're browsing the archive"
    }
    val bold = phase is ConferencePhase.Ongoing || phase is ConferencePhase.BeforeStart
    Text(
        text = text,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = if (phase is ConferencePhase.Ended) JewelTheme.globalColors.text.info else JewelTheme.defaultTextStyle.color,
    )
}

@Composable
private fun ColumnScopedLazyList(
    sessions: List<Session>,
    now: LocalDateTime?,
    scrollTarget: Int?,
    onToggleFavorite: (Session) -> Unit,
    onSessionClick: (Session) -> Unit,
    favoriteIds: Set<Int>,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(scrollTarget) { scrollTarget?.let { listState.animateScrollToItem(it) } }

    LazyColumn(
        state = listState,
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(sessions, key = { it.id }) { session ->
            SessionCard(
                session = session,
                timing = now?.let { sessionTiming(session, it) } ?: SessionTiming.UPCOMING,
                isFavorite = session.id in favoriteIds,
                onToggleFavorite = { onToggleFavorite(session) },
                onClick = { onSessionClick(session) },
            )
        }
    }
}

@Composable
private fun ColumnScope.LoadedAgenda(
    state: AgendaUiState.Loaded,
    onDaySelected: (LocalDate) -> Unit,
    onHallSelected: (HallFilter) -> Unit,
    onFavoritesOnlyChanged: (Boolean) -> Unit,
    onToggleFavorite: (Session) -> Unit,
    onSessionClick: (Session) -> Unit,
) {
    val now = state.now
    state.phase?.let { PhaseBanner(it) }

    ChipRow {
        state.days.forEach { day ->
            Chip(label = formatDayTab(day), selected = day == state.selectedDay) { onDaySelected(day) }
        }
    }
    ChipRow {
        Chip(label = HallFilter.All.label, selected = state.hallFilter is HallFilter.All) {
            onHallSelected(HallFilter.All)
        }
        state.halls.forEach { hall ->
            val filter = HallFilter.Only(hall)
            Chip(label = hall, selected = state.hallFilter == filter) { onHallSelected(filter) }
        }
        Tooltip(tooltip = { Text("Show favorites only") }) {
            Chip(label = "★", selected = state.showFavoritesOnly) {
                onFavoritesOnlyChanged(!state.showFavoritesOnly)
            }
        }
    }

    if (state.sessions.isEmpty()) {
        Text(if (state.showFavoritesOnly) "No favorites for this day yet." else "No sessions for this filter.")
        return
    }

    // When live and viewing today, jump to the first session that hasn't finished yet.
    val scrollTarget = remember(state.sessions, now, state.phase, state.selectedDay) {
        if (state.phase is ConferencePhase.Ongoing && now != null && state.selectedDay == now.date) {
            state.sessions.indexOfFirst { sessionTiming(it, now) != SessionTiming.PAST }.takeIf { it >= 0 }
        } else {
            null
        }
    }

    ColumnScopedLazyList(
        sessions = state.sessions,
        now = now,
        scrollTarget = scrollTarget,
        onToggleFavorite = onToggleFavorite,
        onSessionClick = onSessionClick,
        favoriteIds = state.favoriteIds,
        modifier = Modifier.weight(1f).fillMaxWidth(),
    )
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { content() }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        DefaultButton(onClick = onClick) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick) { Text(label) }
    }
}

@Composable
private fun SessionCard(
    session: Session,
    timing: SessionTiming,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    val muted = JewelTheme.globalColors.text.info
    val titleColor = if (timing == SessionTiming.PAST) muted else JewelTheme.defaultTextStyle.color
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StarToggle(isFavorite = isFavorite, onToggle = onToggleFavorite)
        Column(
            modifier = Modifier.weight(1f).clickable(onClick = onClick),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val prefix = when (timing) {
                SessionTiming.ONGOING -> "● NOW · "
                SessionTiming.PAST -> "done · "
                SessionTiming.UPCOMING -> ""
            }
            Text(
                text = "$prefix${formatTimeRange(session)}  ·  ${session.halls.joinToString()}",
                color = muted,
                fontWeight = if (timing == SessionTiming.ONGOING) FontWeight.Bold else FontWeight.Normal,
            )
            Text(text = session.title, fontWeight = FontWeight.Bold, color = titleColor)
            session.speakerLine?.let { Text(text = it, color = titleColor) }
        }
    }
}

@Composable
internal fun StarToggle(isFavorite: Boolean, onToggle: () -> Unit) {
    Text(
        text = if (isFavorite) "★" else "☆",
        modifier = Modifier.clickable(onClick = onToggle),
    )
}
