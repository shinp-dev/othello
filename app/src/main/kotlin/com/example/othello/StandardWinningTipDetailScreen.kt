package com.example.othello

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun StandardWinningTipDetailScreen(
    tipIndex: Int,
    onBack: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val tip = standardWinningTips[tipIndex]
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val boardMaxSize = when {
        screenWidth <= 320 -> 245.dp
        screenWidth <= 360 -> 275.dp
        else -> 300.dp
    }
    Box(Modifier.fillMaxSize().background(TipsPaper), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .testTag("winning-tips-paper-detail"),
        ) {
            key(tip.id) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                        .padding(horizontal = 17.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        WinningTipsBack(onBack)
                        Text(appString(tip.tier.titleRes), color = TipsMuted, fontSize = 13.sp)
                        Text(appString(R.string.standard_winning_tips_progress, tipIndex + 1, standardWinningTips.size),
                            color = TipsMuted, fontSize = 13.sp)
                    }
                    Text(
                        text = appString(tip.titleRes),
                        modifier = Modifier.fillMaxWidth().semantics { heading() },
                        color = TipsInk, fontSize = 26.sp, lineHeight = 32.sp,
                        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                    )

                    val boardModifier = Modifier.widthIn(max = boardMaxSize).fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                    if (tip.id == TakeLessWinningTipId) {
                        DetailTakeLessComparison(tip, boardModifier)
                    } else {
                        StandardTipBoard(example = tip.boardExample, modifier = boardModifier)
                        DetailBoardCaption(appString(tip.boardCaptionRes))
                    }

                    Text(appString(tip.leadRes), color = TipsInk, fontSize = 15.sp,
                        lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(appString(tip.bodyRes), color = TipsInk, fontSize = 14.sp, lineHeight = 21.sp)
                    DetailTakeaway(appString(tip.takeawayRes))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val previous = appString(R.string.standard_winning_tips_previous)
                val next = appString(R.string.standard_winning_tips_next)
                TipsPageButton("‹  " + previous, Modifier.weight(1f), tipIndex > 0,
                    accessibilityLabel = previous, onClick = onPrevious)
                TipsPageButton(next + "  ›", Modifier.weight(1f), tipIndex < standardWinningTips.lastIndex,
                    accessibilityLabel = next, onClick = onNext)
            }
        }
    }
}

@Composable
private fun ColumnScope.DetailTakeLessComparison(tip: StandardWinningTip, boardModifier: Modifier) {
    var selectedMove by rememberSaveable { mutableStateOf<TakeLessTipMove?>(null) }
    val comparison = remember(tip.boardExample.moves) { takeLessTipComparison(tip.boardExample.moves) }
    val result = selectedMove?.let(comparison::getValue)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TakeLessTipMove.entries.forEach { move ->
            val label = appString(
                when (move) {
                    TakeLessTipMove.MANY -> R.string.standard_winning_tips_compare_many
                    TakeLessTipMove.FEW -> R.string.standard_winning_tips_compare_few
                },
            )
            TipsPageButton(label, Modifier.weight(1f).testTag("winning-tips-compare-${move.name.lowercase()}"),
                selectedMove = selectedMove == move, onClick = { selectedMove = move })
        }
    }
    if (result == null) {
        StandardTipBoard(example = tip.boardExample, modifier = boardModifier)
        DetailBoardCaption(appString(tip.boardCaptionRes))
    } else {
        val nextMoves = result.state.legalMoves
        val markers = buildList {
            add(FantasyBoardMarker(standardTipPosition(result.move.notation), FantasyBoardMarkerStyle.SQUARE_FRAME))
            nextMoves.forEach { add(FantasyBoardMarker(it, FantasyBoardMarkerStyle.GOLD_RING)) }
        }
        val status = appString(R.string.standard_winning_tips_compare_result, result.flipped.size, nextMoves.size)
        FantasyBoard(board = result.state.board, markers = markers, modifier = boardModifier)
        Text(status, Modifier.fillMaxWidth().testTag("winning-tips-compare-result"),
            color = TipsInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        DetailBoardCaption(appString(R.string.standard_winning_tips_compare_legend))
    }
}

@Composable
private fun DetailBoardCaption(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().background(TipsInset, RoundedCornerShape(7.dp))
            .padding(horizontal = 11.dp, vertical = 7.dp),
        color = TipsMuted, fontSize = 13.sp, lineHeight = 19.sp, textAlign = TextAlign.Start,
    )
}

@Composable
private fun DetailTakeaway(text: String) {
    Column(
        modifier = Modifier.fillMaxWidth().border(1.dp, TipsRule, RoundedCornerShape(7.dp))
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(appString(R.string.standard_winning_tips_takeaway_label),
            color = TipsMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(text, color = TipsInk, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TipsPageButton(
    label: String,
    modifier: Modifier,
    enabled: Boolean = true,
    accessibilityLabel: String? = null,
    selectedMove: Boolean? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    val isSelected = selectedMove == true
    Box(
        modifier = modifier.heightIn(min = 48.dp).clip(shape)
            .background(if (isSelected) TipsInk else TipsInset)
            .border(1.dp, if (isSelected) TipsInk else TipsRule, shape)
            .semantics {
                if (accessibilityLabel != null) contentDescription = accessibilityLabel
                if (selectedMove != null) selected = selectedMove
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = when {
            isSelected -> TipsPaper
            enabled -> TipsInk
            else -> Color(0xFF777361)
        }, fontSize = 14.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
    }
}