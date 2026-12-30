package com.example.othello.study.theory

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.board.BoardTextSettingsStore
import com.example.othello.board.CoordinateBoard
import com.example.othello.board.TheoryBoardCandidateLabels
import com.example.othello.board.coordinateLabel
import com.example.othello.board.formatEvaluation
import com.example.othello.designsystem.ChanrivaColors
import com.example.othello.game.Disc
import com.example.othello.game.GameState
import com.example.othello.game.Position
import com.example.othello.theory.TheoryCandidateMetrics
import com.example.othello.theory.TheoryMetricDefinition

@Composable
internal fun TheoryExplorationBoard(
    state: GameState,
    metrics: Map<Position, TheoryCandidateMetrics>,
    selectedMetric: TheoryMetricDefinition,
    evaluations: Map<Position, com.example.othello.analysis.api.MoveEvaluation>,
    running: Boolean,
    onMove: (Position) -> Unit,
) {
    val context = LocalContext.current
    val languageTag = LocalConfiguration.current.locales[0].toLanguageTag()
    val metricName = selectedMetric.text(languageTag).displayName
    val legalMoves = state.legalMoves
    val bestScore = evaluations.maxOfOrNull { it.value.score.value }
    val boardTextSize = remember(context) { BoardTextSettingsStore(context).textSize }

    CoordinateBoard { position, cellModifier ->
        val disc = state.board[position]
        val legal = position in legalMoves
        val evaluation = evaluations[position]
        val metricValue = metrics[position]?.value(selectedMetric.id)
        val isBestMove = evaluation != null && evaluation.score.value == bestScore
        val edaxText = when {
            evaluation != null -> formatEvaluation(evaluation.score.value)
            running -> "…"
            else -> "—"
        }
        val metricText = metricValue?.let(selectedMetric::format) ?: "—"
        val accessibleEdax = when {
            evaluation != null -> edaxText
            running -> context.getString(R.string.theory_value_pending)
            else -> context.getString(R.string.theory_value_unavailable)
        }
        Box(
            cellModifier
                .border(
                    if (isBestMove) 1.dp else 0.dp,
                    if (isBestMove) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                )
                .semantics {
                    contentDescription = if (legal) {
                        context.getString(
                            R.string.theory_candidate_description,
                            position.coordinateLabel(),
                            accessibleEdax,
                            metricName,
                            metricText,
                        )
                    } else {
                        "${position.coordinateLabel()}、" + when (disc) {
                            Disc.BLACK -> context.getString(R.string.black_stone)
                            Disc.WHITE -> context.getString(R.string.white_stone)
                            Disc.EMPTY -> context.getString(R.string.empty_square)
                        }
                    }
                }
                .clickable(enabled = legal) { onMove(position) },
            contentAlignment = Alignment.Center,
        ) {
            if (disc != Disc.EMPTY) {
                Box(
                    Modifier
                        .size(34.dp)
                        .background(
                            if (disc == Disc.BLACK) ChanrivaColors.blackDisc else ChanrivaColors.whiteDisc,
                            CircleShape,
                        )
                        .border(1.dp, ChanrivaColors.discOutline, CircleShape),
                )
            } else if (legal) {
                TheoryBoardCandidateLabels(
                    edaxText = edaxText,
                    metricText = metricText,
                    score = evaluation?.score?.value,
                    isBestMove = isBestMove,
                    textSize = boardTextSize,
                )
            }
        }
    }
}
