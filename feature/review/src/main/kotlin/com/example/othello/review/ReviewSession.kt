package com.example.othello.review

import com.example.othello.analysis.api.AnalysisEngine
import com.example.othello.analysis.api.AnalysisResult
import com.example.othello.analysis.api.AnalysisSettings
import com.example.othello.analysis.api.ReviewPosition
import com.example.othello.game.Disc
import com.example.othello.game.GameState
import com.example.othello.game.MoveOutcome
import com.example.othello.game.Position
import com.example.othello.game.TurnResolver
import com.example.othello.records.FinishReason
import com.example.othello.records.LocalGameRecord
import com.example.othello.records.MatchResult

data class ReviewNavigationState(
    val canGoToFirst: Boolean,
    val canGoToPrevious: Boolean,
    val canGoToNext: Boolean,
    val canGoToLast: Boolean,
)

data class ReviewInput(
    val id: String,
    val moves: List<Position?>,
    val title: String = "",
    val result: MatchResult? = null,
    val finishReason: FinishReason? = null,
    val finishedAtEpochMillis: Long? = null,
    val localRecordId: String? = null,
    val localMemo: String? = null,
)

class ReviewSession(private val input: ReviewInput) {
    private val states = LocalGameRecord.replay(input.moves)
    private val activeVariationMoves = mutableListOf<Position?>()
    private var activeVariationState: GameState? = null
    var cursor: Int = 0
        private set

    val current: GameState get() = activeVariationState ?: states[cursor]
    val isInVariation: Boolean get() = activeVariationState != null
    // Navigation is locked while editing, so the cursor remains at the branch point.
    val currentVariationLine: List<Position?>?
        get() = if (activeVariationMoves.isEmpty()) null else input.moves.take(cursor) + activeVariationMoves
    val mainLineLastPly: Int get() = states.lastIndex
    val navigationState: ReviewNavigationState
        get() {
            val canMoveBackward = !isInVariation && cursor > 0
            val canMoveForward = !isInVariation && cursor < states.lastIndex
            return ReviewNavigationState(
                canGoToFirst = canMoveBackward,
                canGoToPrevious = canMoveBackward,
                canGoToNext = canMoveForward,
                canGoToLast = canMoveForward,
            )
        }

    fun next() { if (navigationState.canGoToNext) cursor++ }
    fun previous() { if (navigationState.canGoToPrevious) cursor-- }
    fun seek(ply: Int) { if (!isInVariation) cursor = ply.coerceIn(0, states.lastIndex) }
    /** Skip passes and the final board, where there is no move to compare. */
    fun seekBeforeLastMoveBy(player: Disc) {
        val ply = input.moves.indices.lastOrNull { input.moves[it] != null && states[it].currentPlayer == player }
        seek(ply ?: 0)
    }

    fun beginVariation() {
        if (isInVariation) return
        activeVariationMoves.clear()
        activeVariationState = states[cursor]
    }

    fun playVariation(position: Position): Boolean {
        val base = activeVariationState ?: return false
        val played = base.play(position) as? MoveOutcome.Played ?: return false
        val resolution = TurnResolver.resolveForcedPasses(played.state)
        activeVariationMoves += position
        repeat(resolution.forcedPasses) { activeVariationMoves += null }
        activeVariationState = resolution.state
        return true
    }

    fun cancelVariation() {
        activeVariationMoves.clear()
        activeVariationState = null
    }

    suspend fun analyze(engine: AnalysisEngine, settings: AnalysisSettings = AnalysisSettings()): AnalysisResult =
        engine.analyze(ReviewPosition(current), settings)
}
