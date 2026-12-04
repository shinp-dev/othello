package com.example.othello

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.othello.game.Board
import com.example.othello.game.Disc
import com.example.othello.game.Position

internal val TipsPaper = Color(0xFFF1E9D6)
internal val TipsInk = Color(0xFF222922)
internal val TipsMuted = Color(0xFF555C4D)
internal val TipsRule = Color(0xFFCFC5AC)
internal val TipsInset = Color(0xFFF9F4E7)

@Composable
internal fun StandardWinningTipsRoute(onBack: () -> Unit) {
    WinningTipsSystemBarContrast()
    var selectedTipId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedIndex = standardWinningTips.indexOfFirst { it.id == selectedTipId }

    BackHandler(enabled = selectedIndex >= 0) { selectedTipId = null }
    if (selectedIndex < 0) {
        StandardWinningTipsIndexScreen(onBack = onBack, onOpenTip = { selectedTipId = it.id })
    } else {
        StandardWinningTipDetailScreen(
            tipIndex = selectedIndex,
            onBack = { selectedTipId = null },
            onPrevious = { standardWinningTips.getOrNull(selectedIndex - 1)?.let { selectedTipId = it.id } },
            onNext = { standardWinningTips.getOrNull(selectedIndex + 1)?.let { selectedTipId = it.id } },
        )
    }
}

@Composable
private fun WinningTipsSystemBarContrast() {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = view.context.findWinningTipsActivity()?.window ?: return
    DisposableEffect(window, view) {
        val controller = WindowCompat.getInsetsController(window, view)
        val previous = controller.isAppearanceLightStatusBars
        val previousNavigation = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
        onDispose {
            controller.isAppearanceLightStatusBars = previous
            controller.isAppearanceLightNavigationBars = previousNavigation
        }
    }
}

private tailrec fun Context.findWinningTipsActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findWinningTipsActivity()
    else -> null
}

@Composable
internal fun WinningTipsBack(onBack: () -> Unit) {
    Text(
        text = "‹  ${appString(R.string.back)}",
        modifier = Modifier.heightIn(min = 48.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .clickable(role = Role.Button, onClick = onBack)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        color = TipsInk,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun StandardWinningTipsIndexScreen(
    onBack: () -> Unit,
    onOpenTip: (StandardWinningTip) -> Unit,
) {
    Box(Modifier.fillMaxSize().background(TipsPaper), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxSize().statusBarsPadding()
                .navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 21.dp, vertical = 8.dp)
                .testTag("winning-tips-paper-index"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WinningTipsBack(onBack)
            Text(
                text = appString(R.string.standard_winning_tips_title),
                modifier = Modifier.semantics { heading() },
                color = TipsInk, fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold, fontSize = 33.sp, lineHeight = 39.sp,
            )
            Text(
                text = appString(R.string.standard_winning_tips_intro),
                color = TipsMuted, fontSize = 14.sp, lineHeight = 21.sp,
            )
            StandardWinningTipTier.entries.forEach { tier ->
                Column(Modifier.fillMaxWidth()) {
                    StandardTipTierSectionHeader(tier)
                    standardWinningTips.filter { it.tier == tier }.forEach { tip ->
                        StandardWinningTipIndexCard(tip = tip, onClick = { onOpenTip(tip) })
                    }
                }
            }
        }
    }
}

@Composable
private fun StandardTipTierSectionHeader(tier: StandardWinningTipTier) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = listOf("Ⅰ", "Ⅱ", "Ⅲ")[tier.ordinal],
                color = TipsMuted, fontFamily = FontFamily.Serif, fontSize = 19.sp,
            )
            Text(
                text = appString(tier.titleRes),
                modifier = Modifier.semantics { heading() },
                color = TipsInk, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        if (tier == StandardWinningTipTier.EXPERT) {
            Text(appString(R.string.standard_winning_tips_expert_supporting),
                color = TipsMuted, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun StandardWinningTipIndexCard(tip: StandardWinningTip, onClick: () -> Unit) {
    val board = remember(tip.boardExample.moves) { standardTipStateFor(tip.boardExample.moves).board }
    Box(Modifier.fillMaxWidth().height(1.dp).background(TipsRule))
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 66.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        WinningTipsMiniBoard(board, Modifier.size(48.dp))
        Text(
            text = appString(tip.titleRes), modifier = Modifier.weight(1f),
            color = TipsInk, fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold,
        )
        Text("›", color = TipsMuted, fontSize = 25.sp)
    }
}

@Composable
private fun WinningTipsMiniBoard(board: Board, modifier: Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFF4F6651))) {
        val cell = size.width / Board.SIZE
        for (line in 1 until Board.SIZE) {
            val coordinate = line * cell
            val lineColor = Color(0xFF899483)
            drawLine(lineColor, Offset(coordinate, 0f), Offset(coordinate, size.height))
            drawLine(lineColor, Offset(0f, coordinate), Offset(size.width, coordinate))
        }
        repeat(Board.SIZE) { row ->
            repeat(Board.SIZE) { column ->
                val color = when (board[Position(row, column)]) {
                    Disc.BLACK -> Color(0xFF1F2520)
                    Disc.WHITE -> Color(0xFFFFF7E6)
                    Disc.EMPTY -> null
                }
                if (color != null) drawCircle(color, cell * 0.38f, Offset((column + 0.5f) * cell, (row + 0.5f) * cell))
            }
        }
    }
}