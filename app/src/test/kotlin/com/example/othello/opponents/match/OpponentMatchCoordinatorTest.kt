package com.example.othello.opponents.match

import com.example.othello.analysis.api.OfficialEvaluationAsset
import com.example.othello.analysis.api.OpponentAiEngine
import com.example.othello.analysis.api.OpponentCandidateProvider
import com.example.othello.analysis.api.OpponentCandidateResult
import com.example.othello.analysis.api.OpponentMoveCandidate
import com.example.othello.analysis.api.OpponentTensionLevel
import com.example.othello.game.Disc
import com.example.othello.game.GameState
import com.example.othello.game.Position
import com.example.othello.match.LocalMatchController
import com.example.othello.match.LocalMatchMode
import com.example.othello.opponents.catalog.animalPack
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Test

class OpponentMatchCoordinatorTest {
    private val evaluation = OfficialEvaluationAsset("/standard/eval.dat", "sha256")

    @Test
    fun passesDedicatedLevelEvaluationAndTensionAndWaitsOnlyForRemainingTargetTime() = runBlocking {
        val match = LocalMatchController(LocalMatchMode.AI, Disc.BLACK)
        assertTrue(match.play(Position(2, 3)))
        val provider = RecordingProvider()
        val waits = mutableListOf<Long>()
        val tensions = mutableListOf<OpponentTensionLevel>()
        val bestScores = mutableListOf<Int?>()
        val times = ArrayDeque(listOf(1_000L, 1_200L))
        val coordinator = OpponentMatchCoordinator(
            match = match,
            engine = OpponentAiEngine(provider),
            config = animalPack().player("koala")!!.ai,
            evaluationData = evaluation,
            monotonicMillis = { times.removeFirst() },
            waitMillis = { waits += it },
            onDecisionReady = { tension, opponentBestScore ->
                tensions += tension
                bestScores += opponentBestScore
            },
        )

        assertTrue(coordinator.play())

        assertEquals(1, provider.edaxLevel)
        assertEquals(evaluation, provider.evaluation)
        assertEquals(provider.selectedMove, match.viewState.moves.last())
        assertEquals(listOf(OpponentTensionLevel.CALM), tensions)
        assertEquals(listOf<Int?>(100), bestScores)
        assertEquals(listOf(320L), waits)
        assertFalse(match.viewState.aiThinking)
    }

    @Test
    fun doesNotAddDelayWhenEvaluationAlreadyExceedsTargetThinkingTime() = runBlocking {
        val match = LocalMatchController(LocalMatchMode.AI, Disc.BLACK)
        assertTrue(match.play(Position(2, 3)))
        val waits = mutableListOf<Long>()
        val times = ArrayDeque(listOf(1_000L, 2_000L))
        val coordinator = OpponentMatchCoordinator(
            match = match,
            engine = OpponentAiEngine(RecordingProvider()),
            config = animalPack().player("koala")!!.ai,
            evaluationData = evaluation,
            monotonicMillis = { times.removeFirst() },
            waitMillis = { waits += it },
        )

        assertTrue(coordinator.play())

        assertTrue(waits.isEmpty())
        assertFalse(match.viewState.aiThinking)
    }

    @Test
    fun cancellationForUndoRejectsACompletedLateSearch() = runBlocking {
        val match = LocalMatchController(LocalMatchMode.AI, Disc.BLACK)
        val initial = match.viewState.game
        assertTrue(match.play(initial.legalMoves.first()))
        val provider = BlockingProvider()
        val coordinator = OpponentMatchCoordinator(
            match = match,
            engine = OpponentAiEngine(provider),
            config = animalPack().player("chick")!!.ai,
            evaluationData = evaluation,
            monotonicMillis = { 0L },
            waitMillis = {},
        )
        val search = async(start = CoroutineStart.DEFAULT) { coordinator.play() }
        provider.started.await()

        coordinator.cancel()
        assertTrue(match.undo() != null)
        provider.release.complete(Unit)

        assertFalse(search.await())
        assertEquals(1, provider.cancelCalls)
        assertEquals(initial, match.viewState.game)
        assertTrue(match.viewState.moves.isEmpty())
        assertTrue(match.viewState.undoUsed)
        assertFalse(match.viewState.aiThinking)
    }

    private class RecordingProvider : OpponentCandidateProvider {
        var edaxLevel: Int? = null
        var evaluation: OfficialEvaluationAsset? = null
        var selectedMove: Position? = null

        override suspend fun evaluate(
            position: GameState,
            edaxLevel: Int,
            evaluationData: OfficialEvaluationAsset,
        ): OpponentCandidateResult {
            this.edaxLevel = edaxLevel
            evaluation = evaluationData
            // Keep the coordinator contract deterministic. Personality randomness belongs
            // to analysis:api tests; alternatives here are intentionally far behind.
            val ranked = position.legalMoves.mapIndexed { index, move ->
                OpponentMoveCandidate(move, score = 100 - index * 100)
            }
            selectedMove = ranked.first().move
            return OpponentCandidateResult(ranked)
        }
    }

    private class BlockingProvider : OpponentCandidateProvider {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var cancelCalls = 0

        override suspend fun evaluate(
            position: GameState,
            edaxLevel: Int,
            evaluationData: OfficialEvaluationAsset,
        ): OpponentCandidateResult {
            started.complete(Unit)
            release.await()
            return OpponentCandidateResult(
                position.legalMoves.map { OpponentMoveCandidate(it, score = 0) },
            )
        }

        override fun cancel() {
            cancelCalls++
        }
    }
}
