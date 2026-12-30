package com.example.othello.opponents

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.othello.R
import com.example.othello.opponents.catalog.InstalledOpponentPack
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import com.example.othello.opponents.catalog.Player
import com.example.othello.opponents.catalog.PlayerKey
import com.example.othello.ui.ContentUpdateRow
import com.example.othello.ui.appString
import java.time.Instant
import kotlinx.coroutines.launch

private val BookInk = Color(0xFF222922)
private val BookCream = Color(0xFFF1E9D6)
private val BookNight = Color(0xFF111616)
private val BookGold = Color(0xFFD6BA80)
private val BookCaption = Color(0xFF555C4D)
private val BookPhotoMat = Color(0xFF2A322D)

@Composable
private fun PhotobookHomeLayout(content: @Composable ColumnScope.(Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(BookNight).statusBarsPadding().navigationBarsPadding().testTag("photobook-home")) {
        val plateHeight = (maxHeight * 0.46f).coerceIn(235.dp, 460.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 21.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(appString(R.string.opponent_home_heading), Modifier.semantics { heading() },
                    color = BookCream, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium)
                Text("PHOTOBOOK", color = BookGold, fontSize = 10.sp, letterSpacing = 2.sp)
            }
            content(plateHeight)
        }
    }
}

internal data class PhotobookPage(val installed: InstalledOpponentPack, val player: Player) {
    val key = PlayerKey(installed.definition.id, player.id)
    val id = "${key.packId}.${key.playerId}"

    // Only the first release has supplemental photos. Later revisions own their artwork.
    val bundledPhoto: String? get() = if (installed.definition.version == 1) {
        "file:///android_asset/opponent-portraits/${key.packId}/${key.playerId}.webp"
    } else null
}

internal fun OpponentPackSnapshot.photobookPages(now: Instant = Instant.now()): List<PhotobookPage> =
    visiblePacks(now).flatMap { installed ->
        installed.definition.players.map { player -> PhotobookPage(installed, player) }
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun OpponentPhotobook(
    opponents: OpponentPackSnapshot,
    onPlayerSelected: (PlayerKey) -> Unit,
    onWinningTips: () -> Unit,
    initialPlayer: PlayerKey? = null,
    onUpdate: (() -> Unit)? = null,
) {
    val pages = opponents.photobookPages()
    val context = LocalContext.current
    val progressStore = remember(context) { OpponentProgressStore(context) }
    val start = pages.indexOfFirst { it.key == initialPlayer }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = start) { pages.size }
    val scope = rememberCoroutineScope()
    PhotobookHomeLayout { plateHeight ->
        if (pages.isNotEmpty()) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().testTag("photobook-pager"),
                key = { pages[it].id },
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
            ) { index ->
                val page = pages[index]
                val progress = remember(page.installed, progressStore) {
                    progressStore.progress(page.installed.definition)
                }
                PhotobookLeaf(page, progress.isCleared(page.player), plateHeight) {
                    onPlayerSelected(page.key)
                }
            }
            if (pages.size > 1) {
                Row(
                    Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val colors = ButtonDefaults.textButtonColors(
                        contentColor = BookGold, disabledContentColor = BookGold.copy(alpha = 0.42f),
                    )
                    TextButton(
                        onClick = { scope.launch { pager.scrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } },
                        enabled = pager.currentPage > 0,
                        colors = colors,
                        modifier = Modifier.testTag("photobook-previous"),
                    ) { Text(appString(R.string.photobook_previous)) }
                    Text(appString(R.string.photobook_page, pager.currentPage + 1, pages.size),
                        color = BookCream, style = MaterialTheme.typography.labelMedium)
                    TextButton(
                        onClick = { scope.launch { pager.scrollToPage((pager.currentPage + 1).coerceAtMost(pages.lastIndex)) } },
                        enabled = pager.currentPage < pages.lastIndex,
                        colors = colors,
                        modifier = Modifier.testTag("photobook-next"),
                    ) { Text(appString(R.string.photobook_next)) }
                }
            }
        } else if (onUpdate == null) {
            Text(appString(R.string.opponent_pack_unavailable), Modifier.padding(24.dp), color = BookCream)
        }
        if (onUpdate != null) {
            Box(Modifier.padding(horizontal = 16.dp).background(BookCream).padding(horizontal = 12.dp)) {
                ContentUpdateRow(onUpdate)
            }
        }
        TextButton(onClick = onWinningTips, modifier = Modifier.testTag("photobook-tips"),
            colors = ButtonDefaults.textButtonColors(contentColor = BookGold)) {
            Text(appString(R.string.winning_tips_title))
        }
    }
}

@Composable
private fun PhotobookLeaf(page: PhotobookPage, cleared: Boolean, height: Dp, open: () -> Unit) {
    val title = opponentText(page.player.name)
    val label = appString(R.string.photobook_open, title)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(8.dp)).background(BookCream)) {
        Box(
            Modifier.fillMaxWidth().height(height).background(BookPhotoMat)
                .testTag("photobook-cover-${page.id}")
                .clickable(role = Role.Button, onClick = open)
                .semantics { contentDescription = label },
        ) {
            OpponentPhoto(page, Modifier.fillMaxSize().testTag("photobook-photo-${page.id}"))
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x10101210), Color.Transparent, Color(0x260C1110))),
            ))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 13.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(appString(R.string.photobook_edition), Modifier.weight(1f), color = BookCaption,
                    style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
                Text(
                    appString(if (cleared) R.string.opponent_ai_level_cleared else R.string.opponent_ai_level,
                        page.player.ai.edaxLevel),
                    color = BookCaption, style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(title, Modifier.padding(top = 5.dp, bottom = 8.dp).semantics { heading() }, color = BookInk,
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.headlineMedium)
            Button(open, modifier = Modifier.testTag("photobook-open-${page.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = BookInk, contentColor = BookCream)) {
                Text(appString(R.string.photobook_enter))
            }
        }
    }
}

/** New downloads can supply the image directly in their installed manifest. */
@Composable
private fun OpponentPhoto(page: PhotobookPage, modifier: Modifier) {
    var photo by remember(page) { mutableStateOf(page.bundledPhoto) }
    AsyncImage(
        model = photo ?: page.installed.image(page.player.portrait),
        onError = { photo = null },
        contentDescription = null,
        modifier = modifier,
        contentScale = if (photo == null) ContentScale.Fit else ContentScale.Crop,
    )
}

@Composable
internal fun OpponentPhotobookAtmosphere(page: PhotobookPage, foregroundAlpha: Float) {
    Box(Modifier.fillMaxSize().background(BookNight)) {
        OpponentPhoto(page, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(BookNight.copy(alpha = foregroundAlpha),
                BookNight.copy(alpha = (foregroundAlpha + 0.12f).coerceAtMost(1f)), BookNight)),
        ))
    }
}
