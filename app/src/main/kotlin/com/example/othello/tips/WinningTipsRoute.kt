package com.example.othello.tips

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.othello.R
import com.example.othello.ui.PaperPageSystemBars
import com.example.othello.ui.appString

internal val TipsPaper = Color(0xFFF1E9D6)
internal val TipsInk = Color(0xFF222922)
internal val TipsMuted = Color(0xFF555C4D)
internal val TipsRule = Color(0xFFCFC5AC)
internal val TipsInset = Color(0xFFF9F4E7)

@Composable
internal fun WinningTipsRoute(onBack: () -> Unit) {
    PaperPageSystemBars(edgeToEdgeOnly = false)
    var selectedTipId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedIndex = winningTips.indexOfFirst { it.id == selectedTipId }

    BackHandler(enabled = selectedIndex >= 0) { selectedTipId = null }
    if (selectedIndex < 0) {
        WinningTipsIndexScreen(onBack = onBack, onOpenTip = { selectedTipId = it.id })
    } else {
        WinningTipDetailScreen(
            tipIndex = selectedIndex,
            onBack = { selectedTipId = null },
            onPrevious = { winningTips.getOrNull(selectedIndex - 1)?.let { selectedTipId = it.id } },
            onNext = { winningTips.getOrNull(selectedIndex + 1)?.let { selectedTipId = it.id } },
        )
    }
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
private fun WinningTipsIndexScreen(
    onBack: () -> Unit,
    onOpenTip: (WinningTip) -> Unit,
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
                text = appString(R.string.winning_tips_title),
                modifier = Modifier.semantics { heading() },
                color = TipsInk, fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold, fontSize = 33.sp, lineHeight = 39.sp,
            )
            Text(
                text = appString(R.string.winning_tips_intro),
                color = TipsMuted, fontSize = 14.sp, lineHeight = 21.sp,
            )
            WinningTipTier.entries.forEach { tier ->
                Column(Modifier.fillMaxWidth()) {
                    TipTierSectionHeader(tier)
                    winningTips.filter { it.tier == tier }.forEach { tip ->
                        WinningTipIndexCard(tip = tip, onClick = { onOpenTip(tip) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TipTierSectionHeader(tier: WinningTipTier) {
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
        if (tier == WinningTipTier.EXPERT) {
            Text(appString(R.string.winning_tips_expert_supporting),
                color = TipsMuted, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun WinningTipIndexCard(tip: WinningTip, onClick: () -> Unit) {
    val board = remember(tip.boardExample.moves) { tipStateFor(tip.boardExample.moves).board }
    Box(Modifier.fillMaxWidth().height(1.dp).background(TipsRule))
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 66.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        WinningTipsBoardDiagram(board, modifier = Modifier.size(48.dp), miniature = true)
        Text(
            text = appString(tip.titleRes), modifier = Modifier.weight(1f),
            color = TipsInk, fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold,
        )
        Text("›", color = TipsMuted, fontSize = 25.sp)
    }
}
