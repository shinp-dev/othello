package com.example.othello.opponents.match

import com.example.othello.analysis.api.OfficialEvaluationAsset
import com.example.othello.analysis.api.OpponentAiConfig
import com.example.othello.analysis.api.OpponentAiEngine
import com.example.othello.analysis.api.OpponentTensionLevel
import com.example.othello.match.LocalMatchController
import com.example.othello.match.LocalMatchMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Local-match adapter around the UI-independent Opponent AI engine. */
internal class OpponentMatchCoordinator(
    private val match: LocalMatchController,
    private val engine: OpponentAiEngine,
    private val config: OpponentAiConfig,
    private val evaluationData: OfficialEvaluationAsset,
    private val monotonicMillis: () -> Long = { System.nanoTime() / 1_000_000L },
    private val waitMillis: suspend (Long) -> Unit = { delay(it) },
    private val onDecisionReady: (OpponentTensionLevel, Int?) -> Unit = { _, _ -> },
) {
    suspend fun play(): Boolean {
        if (match.viewState.mode != LocalMatchMode.AI ||
            match.viewState.game.currentPlayer != match.viewState.aiDisc ||
            match.viewState.completedRecord != null || match.viewState.aiThinking
        ) return false
        if (match.viewState.game.legalMoves.isEmpty()) return match.passAiTurn()
        val request = match.beginAiTurn() ?: return false
        val startedAt = monotonicMillis()
        return try {
            val result = engine.chooseMove(request.position, config, evaluationData)
            if (!result.available) {
                match.showAiError(request, result.message ?: "Opponent AI is unavailable")
                false
            } else {
                val move = result.move?.takeIf { it in request.position.legalMoves }
                if (move == null) {
                    match.showAiError(request, "Opponent AI returned no legal move")
                    false
                } else {
                    onDecisionReady(result.tensionLevel, result.opponentBestScore)
                    val elapsedMs = (monotonicMillis() - startedAt).coerceAtLeast(0L)
                    val remainingThinkMs = (result.targetThinkTimeMs - elapsedMs).coerceAtLeast(0L)
                    if (remainingThinkMs > 0L) waitMillis(remainingThinkMs)
                    match.playAiMove(request, move)
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            match.showAiError(request, failure.message ?: "Opponent AI move failed")
            false
        } finally {
            match.finishAiTurn(request)
        }
    }

    fun cancel() {
        engine.cancel()
        match.cancelAiTurn()
    }
}
