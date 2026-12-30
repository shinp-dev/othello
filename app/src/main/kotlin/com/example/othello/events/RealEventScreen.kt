package com.example.othello.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaColors
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.ui.ContentUpdateRow
import com.example.othello.ui.PageBackground
import com.example.othello.ui.PaperPageAccent
import com.example.othello.ui.PaperPageCaption
import com.example.othello.ui.PaperPageHeader
import com.example.othello.ui.PaperPageInk
import com.example.othello.ui.PaperPageLeaf
import com.example.othello.ui.PaperPageRule
import com.example.othello.ui.PaperPageSystemBars
import com.example.othello.ui.PaperPageTint
import com.example.othello.ui.appString
import com.example.othello.ui.tryOpenLink
import java.net.URI
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.delay

private const val REAL_EVENT_PREVIEW_COUNT = 4

@Composable
internal fun RealEventRoute(
    onBack: () -> Unit,
    state: RealEventUiState,
    onUpdate: () -> Unit,
) {
    var today by remember { mutableStateOf(LocalDate.now(eventZone)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        today = LocalDate.now(eventZone)
    }
    LaunchedEffect(today) {
        // Also expire events when this screen remains open across midnight in Japan.
        val now = java.time.ZonedDateTime.now(eventZone)
        val midnight = today.plusDays(1).atStartOfDay(eventZone)
        // Duration.toMillis truncates; wake just after the boundary so the date changes.
        delay(Duration.between(now, midnight).toMillis().coerceAtLeast(0L) + 1L)
        today = LocalDate.now(eventZone)
    }

    RealEventScreen(
        state = remember(state, today) { state.forEventDay(today) },
        onBack = onBack,
        onRetry = onUpdate,
    )
}

@Composable
internal fun RealEventScreen(
    state: RealEventUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    PaperPageSystemBars()
    val uriHandler = LocalUriHandler.current
    var detail by remember(state) { mutableStateOf<RealEvent?>(null) }
    detail?.let { event ->
        var linkFailed by remember(event) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text(event.eventName) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (event.date == event.endDate) event.date else "${event.date} – ${event.endDate}")
                    Text("${event.prefectureName}  ${event.venueName}")
                    Text(appString(R.string.real_event_retrieved_date, event.retrievedDate))
                    Text(URI(event.sourceUrl).host)
                    if (linkFailed) Text(appString(R.string.real_event_link_failed), color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(onClick = { linkFailed = !tryOpenLink(event.sourceUrl, uriHandler::openUri) }) {
                    Text(appString(R.string.real_event_source))
                }
            },
            dismissButton = { OutlinedButton(onClick = { detail = null }) { Text(appString(R.string.back)) } },
        )
    }
    var showAllEvents by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = PageBackground) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),

            contentPadding = PaddingValues(ChanrivaSpacing.page),
            verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.section),
        ) {
            item {
                PaperPageHeader(appString(R.string.real_event), onBack)
            }

            if (state == RealEventUiState.Failed || (state is RealEventUiState.Loaded && state.needsUpdate)) {
                item { ContentUpdateRow(onRetry) }
            }
            when (state) {
                RealEventUiState.Failed -> Unit

                is RealEventUiState.Loaded -> {
                    val events = state.events.sortedWith(
                        compareBy<RealEvent>({ it.date }, { it.prefectureCode }, { it.eventName }),
                    )
                    val prefectureCount = events.map { it.prefectureCode }.distinct().size

                    item {
                        RealEventSectionHeader(
                            title = appString(R.string.real_event_discovered_title),
                            supporting = appString(R.string.real_event_discovered_supporting),
                            trailing = if (events.isEmpty()) null else appString(
                                R.string.real_event_summary,
                                prefectureCount,
                                events.size,
                            ),
                        )
                    }

                    if (events.isEmpty()) {
                        item {
                            Text(
                                text = appString(R.string.real_event_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = PaperPageCaption,
                            )
                        }
                    } else {
                        val visibleEvents = if (showAllEvents) events else events.take(REAL_EVENT_PREVIEW_COUNT)
                        items(
                            items = visibleEvents,
                        ) { event ->
                            RealEventCard(
                                event = event,
                                onClick = { detail = event },
                            )
                        }

                        if (events.size > REAL_EVENT_PREVIEW_COUNT) {
                            item {
                                OutlinedButton(
                                    onClick = { showAllEvents = !showAllEvents },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, PaperPageAccent),
                                ) {
                                    Text(
                                        text = if (showAllEvents) {
                                            appString(R.string.real_event_less)
                                        } else {
                                            appString(R.string.real_event_more, events.size)
                                        },
                                        color = PaperPageAccent,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                OfficialOthelloBlockLinks()
            }
        }
    }
}

@Composable
internal fun RealEventSectionHeader(
    title: String,
    supporting: String,
    trailing: String? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 28.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(PaperPageAccent),
            )
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = PaperPageInk,
            )
            trailing?.let {
                Text(
                    text = it,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(PaperPageLeaf)
                        .border(1.dp, PaperPageRule, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = PaperPageAccent,
                    maxLines = 2,
                )
            }
        }
        Row(
            modifier = Modifier.padding(start = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = supporting,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodyMedium,
                color = PaperPageCaption,
            )
            Spacer(Modifier.width(8.dp))
            OthelloMiniDiscs()
        }
    }
}

@Composable
private fun OthelloMiniDiscs() {
    Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
        Box(
            Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(ChanrivaColors.blackDisc)
                .border(1.dp, PaperPageRule, CircleShape),
        )
        Box(
            Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(ChanrivaColors.whiteDisc)
                .border(1.dp, PaperPageRule, CircleShape),
        )
    }
}

@Composable
private fun RealEventCard(
    event: RealEvent,
    onClick: () -> Unit,
) {
    val dateParts = event.date.split('-')
    val year = dateParts.getOrNull(0).orEmpty()
    val monthDay = if (dateParts.size == 3) "${dateParts[1]}/${dateParts[2]}" else event.date.replace('-', '/')

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = PaperPageLeaf),
        border = BorderStroke(1.dp, PaperPageRule),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 54.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(PaperPageAccent),
            )
            Column(
                modifier = Modifier.width(72.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = year,
                    style = MaterialTheme.typography.labelSmall,
                    color = PaperPageCaption,
                )
                Text(
                    text = monthDay,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = PaperPageInk,
                    maxLines = 1,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = event.prefectureName.removeSuffix("都").removeSuffix("道").removeSuffix("府").removeSuffix("県"),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(PaperPageTint)
                        .border(1.dp, PaperPageAccent, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = PaperPageAccent,
                    maxLines = 1,
                )
                Text(
                    text = event.eventName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PaperPageInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = event.venueName,
                    style = MaterialTheme.typography.bodySmall,
                    color = PaperPageCaption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "›",
                style = MaterialTheme.typography.headlineSmall,
                color = PaperPageAccent,
            )
        }
    }
}
