package com.example.othello.tips

import androidx.annotation.StringRes
import com.example.othello.R
import com.example.othello.game.GameState
import com.example.othello.game.MoveOutcome
import com.example.othello.game.Position

internal enum class WinningTipTier(@param:StringRes val titleRes: Int) {
    BASIC(R.string.winning_tips_tier_basic),
    STEP_UP(R.string.winning_tips_tier_step_up),
    EXPERT(R.string.winning_tips_tier_expert),
}

internal data class TipBoardExample(
    val moves: List<String>,
    val focusSquares: Set<String> = emptySet(),
    val warningSquares: Set<String> = emptySet(),
    val frameSquares: Set<String> = emptySet(),
)

internal data class WinningTip(
    val id: String,
    val tier: WinningTipTier,
    @param:StringRes val titleRes: Int,
    @param:StringRes val leadRes: Int,
    @param:StringRes val bodyRes: Int,
    @param:StringRes val takeawayRes: Int,
    @param:StringRes val boardCaptionRes: Int,
    val boardExample: TipBoardExample,
)

private fun moves(value: String): List<String> = value.split(" ")

internal const val TakeLessWinningTipId = "take-less-early"

internal enum class TakeLessTipMove(val notation: String) {
    MANY("a3"),
    FEW("c4"),
}

internal data class TakeLessTipResult(
    val move: TakeLessTipMove,
    val state: GameState,
    val flipped: List<Position>,
)

internal fun takeLessTipComparison(moves: List<String>): Map<TakeLessTipMove, TakeLessTipResult> {
    val startingState = tipStateFor(moves)
    return TakeLessTipMove.entries.associateWith { move ->
        val result = startingState.play(tipPosition(move.notation)) as? MoveOutcome.Played
            ?: error("Illegal comparison move: " + move.notation)
        TakeLessTipResult(move, result.state, result.flipped)
    }
}

internal val winningTips: List<WinningTip> = listOf(
    WinningTip(
        id = TakeLessWinningTipId,
        tier = WinningTipTier.BASIC,
        titleRes = R.string.winning_tip_take_less_title,
        leadRes = R.string.winning_tip_take_less_lead,
        bodyRes = R.string.winning_tip_take_less_body,
        takeawayRes = R.string.winning_tip_take_less_takeaway,
        boardCaptionRes = R.string.winning_tip_take_less_caption,
        boardExample = TipBoardExample(
            moves = moves("d3 c3 b3 e3 f3 c5 f6 g2 b5"),
            focusSquares = setOf(TakeLessTipMove.FEW.notation),
            warningSquares = setOf(TakeLessTipMove.MANY.notation),
        ),
    ),
    WinningTip(
        id = "limit-mobility",
        tier = WinningTipTier.BASIC,
        titleRes = R.string.winning_tip_mobility_title,
        leadRes = R.string.winning_tip_mobility_lead,
        bodyRes = R.string.winning_tip_mobility_body,
        takeawayRes = R.string.winning_tip_mobility_takeaway,
        boardCaptionRes = R.string.winning_tip_mobility_caption,
        boardExample = TipBoardExample(
            moves = moves("d3 c3 b3 e3 f3 c5 f6 g2"),
            focusSquares = setOf("f4"),
            warningSquares = setOf("d6"),
        ),
    ),
    WinningTip(
        id = "corners",
        tier = WinningTipTier.BASIC,
        titleRes = R.string.winning_tip_corner_title,
        leadRes = R.string.winning_tip_corner_lead,
        bodyRes = R.string.winning_tip_corner_body,
        takeawayRes = R.string.winning_tip_corner_takeaway,
        boardCaptionRes = R.string.winning_tip_corner_caption,
        boardExample = TipBoardExample(
            moves = moves("c4 c5 b6 d3 c2 a7 d6 e7 d7 e3 b5 d2 f7 b1 b7 c6 e6"),
            focusSquares = setOf("a8"),
        ),
    ),
    WinningTip(
        id = "avoid-x-square",
        tier = WinningTipTier.BASIC,
        titleRes = R.string.winning_tip_x_square_title,
        leadRes = R.string.winning_tip_x_square_lead,
        bodyRes = R.string.winning_tip_x_square_body,
        takeawayRes = R.string.winning_tip_x_square_takeaway,
        boardCaptionRes = R.string.winning_tip_x_square_caption,
        boardExample = TipBoardExample(
            moves = moves("c4 c5 b6 d3 c2 a7 d6 e7 d7 e3 b5 d2 f7 b1 b7 c6 e6 e8 d1 a8 c7 a4 b8 c3"),
            focusSquares = setOf("a1"),
            warningSquares = setOf("b2"),
            frameSquares = setOf("a1"),
        ),
    ),
    WinningTip(
        id = "do-not-rush-edge",
        tier = WinningTipTier.STEP_UP,
        titleRes = R.string.winning_tip_edge_title,
        leadRes = R.string.winning_tip_edge_lead,
        bodyRes = R.string.winning_tip_edge_body,
        takeawayRes = R.string.winning_tip_edge_takeaway,
        boardCaptionRes = R.string.winning_tip_edge_caption,
        boardExample = TipBoardExample(
            moves = moves("c4 c5 b6 d3 c2 a7 d6 e7 d7 e3 b5 d2"),
            focusSquares = setOf("e2"),
            warningSquares = setOf("f8"),
        ),
    ),
    WinningTip(
        id = "count-at-end",
        tier = WinningTipTier.STEP_UP,
        titleRes = R.string.winning_tip_endgame_title,
        leadRes = R.string.winning_tip_endgame_lead,
        bodyRes = R.string.winning_tip_endgame_body,
        takeawayRes = R.string.winning_tip_endgame_takeaway,
        boardCaptionRes = R.string.winning_tip_endgame_caption,
        boardExample = TipBoardExample(
            moves = moves("c4 c5 b6 d3 c2 a7 d6 e7 d7 e3 b5 d2 f7 b1 b7 c6 e6 e8 d1 a8 c7 a4 b8 c3 f5 e1 b3 c1 b2 a2 d8 f8 a1 f6 g7 g4 b4 a3 g8 a6 g5 g6 a5 h7 h3 g3 g2 h6 f2 g1"),
            focusSquares = setOf("e2"),
        ),
    ),
    WinningTip(
        id = "stable-discs",
        tier = WinningTipTier.STEP_UP,
        titleRes = R.string.winning_tip_stable_title,
        leadRes = R.string.winning_tip_stable_lead,
        bodyRes = R.string.winning_tip_stable_body,
        takeawayRes = R.string.winning_tip_stable_takeaway,
        boardCaptionRes = R.string.winning_tip_stable_caption,
        boardExample = TipBoardExample(
            moves = moves("c4 c5 b6 d3 c2 a7 d6 e7 d7 e3 b5 d2 f7 b1 b7 c6 e6 a8"),
            focusSquares = setOf("a8"),
            frameSquares = setOf("a8"),
        ),
    ),
    WinningTip(
        id = "parity",
        tier = WinningTipTier.EXPERT,
        titleRes = R.string.winning_tip_parity_title,
        leadRes = R.string.winning_tip_parity_lead,
        bodyRes = R.string.winning_tip_parity_body,
        takeawayRes = R.string.winning_tip_parity_takeaway,
        boardCaptionRes = R.string.winning_tip_parity_caption,
        boardExample = TipBoardExample(
            moves = moves("c4 c5 b6 d3 c2 a7 d6 e7 d7 e3 b5 d2 f7 b1 b7 c6 e6 e8 d1 a8 c7 a4 b8 c3 f5 e1 b3 c1 b2 a2 d8 f8 a1 f6 g7 g4 b4 a3 g8 a6 g5 g6 a5 h7 h3 g3 g2 h6 f2 g1"),
            focusSquares = setOf("h1", "h2"),
        ),
    ),
    WinningTip(
        id = "count-tempo",
        tier = WinningTipTier.EXPERT,
        titleRes = R.string.winning_tip_tempo_title,
        leadRes = R.string.winning_tip_tempo_lead,
        bodyRes = R.string.winning_tip_tempo_body,
        takeawayRes = R.string.winning_tip_tempo_takeaway,
        boardCaptionRes = R.string.winning_tip_tempo_caption,
        boardExample = TipBoardExample(
            moves = moves("c4 c5 b6 d3 c2 a7 d6 e7 d7 e3 b5 d2 f7 b1 b7 c6 e6 e8 d1 a8 c7 a4 b8 c3 f5 e1 b3 c1 b2 a2 d8 f8 a1 f6 g7 g4 b4 a3 g8 a6 g5 g6 a5 h7 h3 g3 g2 h6 f2 g1"),
            focusSquares = setOf("f1", "e2", "f3"),
        ),
    ),
)

internal fun tipStateFor(moves: List<String>): GameState {
    var state = GameState()
    moves.forEach { notation ->
        if (state.legalMoves.isEmpty()) {
            state = when (val pass = state.pass()) {
                is MoveOutcome.Passed -> pass.state
                else -> error("Tip fixture cannot pass before $notation: $pass")
            }
        }
        state = when (val outcome = state.play(tipPosition(notation))) {
            is MoveOutcome.Played -> outcome.state
            else -> error("Illegal tip fixture move $notation: $outcome")
        }
    }
    return state
}
