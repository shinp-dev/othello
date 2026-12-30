package com.example.othello.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaColors
import com.example.othello.game.Disc
import com.example.othello.game.GameState
import com.example.othello.game.Position

@Composable
internal fun ReviewBoard(
    state: GameState,
    variationEnabled: Boolean,
    evaluations: Map<Position, com.example.othello.analysis.api.MoveEvaluation>,
    onMove: (Position) -> Unit,
) {
    val context = LocalContext.current
    val bestScore = evaluations.maxOfOrNull { it.value.score.value }
    CoordinateBoard { position, cellModifier ->
        val disc = state.board[position]
        val legal = variationEnabled && position in state.legalMoves
        val evaluation = evaluations[position]
        val isBestMove = evaluation != null && evaluation.score.value == bestScore
        Box(
            cellModifier
                .border(
                    if (isBestMove) 1.dp else 0.dp,
                    if (isBestMove) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                )
                .semantics {
                    contentDescription = buildString {
                        append("${position.coordinateLabel()}、")
                        append(when (disc) {
                            Disc.BLACK -> context.getString(R.string.black_stone)
                            Disc.WHITE -> context.getString(R.string.white_stone)
                            Disc.EMPTY -> if (position in state.legalMoves) context.getString(R.string.legal_move) else context.getString(R.string.empty_square)
                        })
                        evaluation?.let { append(context.getString(R.string.evaluation_value, formatEvaluation(it.score.value))) }
                    }
                }
                .clickable(enabled = legal) { onMove(position) },
            contentAlignment = Alignment.Center,
        ) {
            if (disc != Disc.EMPTY) Box(
                Modifier
                    .size(34.dp)
                    .background(if (disc == Disc.BLACK) ChanrivaColors.blackDisc else ChanrivaColors.whiteDisc, CircleShape)
                    .border(1.dp, ChanrivaColors.discOutline, CircleShape),
            )
            else if (evaluation != null) {
                val score = evaluation.score
                Text(formatEvaluation(score.value), color = evaluationColor(score.value, isBestMove), style = MaterialTheme.typography.labelSmall)
            } else if (legal) Box(Modifier.size(10.dp).background(ChanrivaColors.legalMove, CircleShape))
        }
    }
}

internal fun formatEvaluation(value: Int): String = if (value > 0) "+$value" else value.toString()
