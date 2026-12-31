package com.example.othello.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.othello.Chapter
import com.example.othello.R
import com.example.othello.board.ActiveMatches
import com.example.othello.events.RealEventRoute
import com.example.othello.opponents.OpponentPhotobook
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import com.example.othello.opponents.match.OpponentMatchRoute
import com.example.othello.startup.AppContent
import com.example.othello.startup.AppContentLoader
import com.example.othello.study.StudyRoute
import com.example.othello.tips.WinningTipsRoute
import com.example.othello.ui.PageBackground
import com.example.othello.ui.PaperPageAccent
import com.example.othello.ui.PaperPageInk
import com.example.othello.ui.appString

private enum class CasualPage { PHOTOBOOK, MATCH, TIPS }

@Composable
internal fun HomeRoute(loader: AppContentLoader, matches: ActiveMatches) {
    var request by remember { mutableIntStateOf(0) }
    var chapter by rememberSaveable { mutableStateOf(Chapter.HOME) }
    var loaded by remember(loader, request) { mutableStateOf<AppContent?>(null) }
    LaunchedEffect(loader, request) {
        loaded = loader.prepare(retryFailed = request > 0)
    }
    val content = loaded
    if (content == null) {
        Surface(Modifier.fillMaxSize(), color = PageBackground) {
            Column(
                Modifier.safeDrawingPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                CircularProgressIndicator(Modifier.size(32.dp), color = PaperPageAccent)
                Text(appString(R.string.content_preparing), color = PaperPageInk)
            }
        }
        return
    }
    val update = { request += 1 }
    val home = { chapter = Chapter.HOME }
    BackHandler(enabled = chapter != Chapter.HOME, onBack = home)
    when (chapter) {
        Chapter.HOME -> HomeScreen(onUpdate = if (content.needsUpdate) update else null) { chapter = it }
        Chapter.EVENTS -> RealEventRoute(onBack = home, state = content.events, onUpdate = update)
        Chapter.STUDY -> StudyRoute(matches, onExit = { home() })
        Chapter.CASUAL -> CasualRoute(content, matches, update, home)
    }
}

@Composable
private fun CasualRoute(content: AppContent, matches: ActiveMatches, onUpdate: () -> Unit, onBack: () -> Unit) {
    var selected by remember { mutableStateOf(matches.opponent?.key) }
    var page by remember { mutableStateOf(if (selected != null) CasualPage.MATCH else CasualPage.PHOTOBOOK) }
    val photobook = {
        matches.leave()
        page = CasualPage.PHOTOBOOK
    }
    BackHandler(enabled = page != CasualPage.PHOTOBOOK, onBack = photobook)
    when (page) {
        CasualPage.PHOTOBOOK -> OpponentPhotobook(
            content.opponents ?: OpponentPackSnapshot(emptyList()),
            onPlayerSelected = {
                selected = it
                page = CasualPage.MATCH
            },
            onWinningTips = { page = CasualPage.TIPS },
            initialPlayer = selected,
            onUpdate = if (content.needsOpponents) onUpdate else null,
        )
        CasualPage.TIPS -> WinningTipsRoute(onBack = photobook)
        CasualPage.MATCH -> OpponentMatchRoute(
            requireNotNull(content.opponents), selected, content.evaluation, matches, onUpdate, photobook,
        )
    }
}
