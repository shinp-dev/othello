package com.example.othello.analysis.api

import com.example.othello.game.GameState
import com.example.othello.game.Position

data class ReviewPosition(val state: GameState)

data class AnalysisAsset(
    val appPrivatePath: String,
    val identitySha256: String,
)

sealed interface EvaluationDataSource {
    data object None : EvaluationDataSource
    data class Imported(val asset: AnalysisAsset) : EvaluationDataSource
}

sealed interface BookSource {
    data object None : BookSource
    data class ImportedBook(val asset: AnalysisAsset) : BookSource
}

/** Review-analysis settings for evaluating every legal candidate. */
data class AnalysisSettings(
    val level: Int = DEFAULT_LEVEL,
    val timePerCandidateMs: Int = DEFAULT_TIME_PER_CANDIDATE_MS,
    val evaluationData: EvaluationDataSource = EvaluationDataSource.None,
    val bookSource: BookSource = BookSource.None,
) {
    init {
        require(level in MIN_LEVEL..MAX_LEVEL) { "analysis level must be in 1..18" }
        require(
            timePerCandidateMs in MIN_TIME_PER_CANDIDATE_MS..MAX_TIME_PER_CANDIDATE_MS &&
                (timePerCandidateMs - MIN_TIME_PER_CANDIDATE_MS) % TIME_PER_CANDIDATE_STEP_MS == 0,
        ) { "analysis time per candidate is unsupported" }
    }

    companion object {
        const val DEFAULT_LEVEL = 6
        const val MIN_LEVEL = 1
        const val MAX_LEVEL = 18
        const val DEFAULT_TIME_PER_CANDIDATE_MS = 2_000
        const val MIN_TIME_PER_CANDIDATE_MS = 500
        const val MAX_TIME_PER_CANDIDATE_MS = 10_000
        const val TIME_PER_CANDIDATE_STEP_MS = 500
    }
}

enum class EvaluationPerspective { SIDE_TO_MOVE }

/**
 * HEURISTIC is Edax's depth-dependent estimate in final-disc-difference units.
 * EXACT is a complete endgame result. BOOK is the score stored in the imported Edax book.
 */
enum class EvaluationKind { EXACT, HEURISTIC, BOOK }

data class EvaluationScore(
    val value: Int,
    val perspective: EvaluationPerspective,
    val kind: EvaluationKind,
    val searchedDepth: Int? = null,
    val selectivityPercent: Int? = null,
)

data class MoveEvaluation(val move: Position, val score: EvaluationScore)

data class AnalysisResult(
    val evaluations: List<MoveEvaluation>,
    val available: Boolean = true,
    val message: String? = null,
)

interface AnalysisEngine {
    suspend fun analyze(position: ReviewPosition, settings: AnalysisSettings): AnalysisResult
    fun cancel() = Unit
    fun clearCache() = Unit
}
