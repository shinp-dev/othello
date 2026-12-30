package com.example.othello.analysis.api

import com.example.othello.game.GameState
import com.example.othello.game.Position

data class OfficialEvaluationAsset(
    val appPrivatePath: String,
    val identitySha256: String,
)

data class OpponentMoveCandidate(
    val move: Position,
    val score: Int,
)

data class OpponentCandidateResult(
    val rankedCandidates: List<OpponentMoveCandidate>,
    val available: Boolean = true,
    val message: String? = null,
)

interface OpponentCandidateProvider {
    suspend fun evaluate(
        position: GameState,
        edaxLevel: Int,
        evaluationData: OfficialEvaluationAsset,
    ): OpponentCandidateResult

    fun cancel() = Unit
}

/** Strength and personality supplied by the opponent pack. */
data class OpponentAiConfig(
    val edaxLevel: Int,
    val personality: OpponentAiPersonality,
) {
    init {
        require(edaxLevel in supportedLevels) { "Opponent Edax level must be in $supportedLevels" }
    }

    companion object {
        val supportedLevels: IntRange = 1..4
    }
}

data class OpponentAiMoveResult(
    val move: Position?,
    val targetThinkTimeMs: Long = 0L,
    val personalityId: OpponentAiPersonalityId? = null,
    val tensionLevel: OpponentTensionLevel = OpponentTensionLevel.CALM,
    /**
     * Best evaluation from the AI side-to-move perspective for this decision.
     * Null for forced moves, which intentionally skip candidate evaluation.
     */
    val opponentBestScore: Int? = null,
    val available: Boolean = true,
    val message: String? = null,
)

/**
 * The opponent AI evaluates through its own candidate provider,
 * delegates behavior to the configured personality, and never accepts Study eval/book settings.
 */
class OpponentAiEngine(
    private val candidateProvider: OpponentCandidateProvider,
) {
    suspend fun chooseMove(
        position: GameState,
        config: OpponentAiConfig,
        evaluationData: OfficialEvaluationAsset,
    ): OpponentAiMoveResult {
        if (position.legalMoves.isEmpty()) return OpponentAiMoveResult(null)
        if (position.legalMoves.size == 1) {
            val move = position.legalMoves.single()
            val context = OpponentDecisionContext.forced(position)
            return OpponentAiMoveResult(
                move = move,
                targetThinkTimeMs = config.personality.thinkTimePolicy.targetThinkTimeMs(context, move),
                personalityId = config.personality.id,
                tensionLevel = config.personality.tensionPolicy.evaluate(context),
            )
        }

        return chooseFromRankedCandidates(position, config, evaluationData)
    }

    fun cancel() = candidateProvider.cancel()

    private suspend fun chooseFromRankedCandidates(
        position: GameState,
        config: OpponentAiConfig,
        evaluationData: OfficialEvaluationAsset,
    ): OpponentAiMoveResult {
        val result = candidateProvider.evaluate(position, config.edaxLevel, evaluationData)
        if (!result.available) return unavailable(result.message)
        val candidateMoves = result.rankedCandidates.map { it.move }
        if (candidateMoves.toSet() != position.legalMoves || candidateMoves.size != position.legalMoves.size) {
            return unavailable("Opponent AI candidate set is invalid")
        }

        val context = OpponentDecisionContext(position, result.rankedCandidates)
        val move = config.personality.moveSelectionPolicy.select(context)
            ?.takeIf { it in position.legalMoves }
            ?: return unavailable("Opponent AI selected no legal move")
        return OpponentAiMoveResult(
            move = move,
            targetThinkTimeMs = config.personality.thinkTimePolicy.targetThinkTimeMs(context, move),
            personalityId = config.personality.id,
            tensionLevel = config.personality.tensionPolicy.evaluate(context),
            opponentBestScore = context.bestScore,
        )
    }

    private fun unavailable(message: String?) = OpponentAiMoveResult(
        move = null,
        available = false,
        message = message,
    )
}
