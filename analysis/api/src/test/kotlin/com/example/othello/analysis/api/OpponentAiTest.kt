package com.example.othello.analysis.api

import com.example.othello.game.Board
import com.example.othello.game.Disc
import com.example.othello.game.GameState
import kotlinx.coroutines.runBlocking
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OpponentAiTest {
    @Test
    fun naturalPolicyCanVaryAmongCloseTopMovesEarly() {
        val candidates = initialCandidates()
        val context = OpponentDecisionContext(GameState(ply = 0), candidates)

        val third = OpponentWeightedMoveSelectionPolicy(profile()) { 0.50 }.select(context)
        val fourth = OpponentWeightedMoveSelectionPolicy(profile()) { 0.90 }.select(context)

        assertEquals(candidates[2].move, third)
        assertEquals(candidates[3].move, fourth)
    }

    @Test
    fun naturalPolicyGraduallyFavorsBestMoveLateInGame() {
        val candidates = initialCandidates()
        val policy = OpponentWeightedMoveSelectionPolicy(profile()) { 0.15 }

        assertEquals(candidates[1].move, policy.select(OpponentDecisionContext(GameState(ply = 0), candidates)))
        assertEquals(candidates[0].move, policy.select(OpponentDecisionContext(GameState(ply = 50), candidates)))
    }

    @Test
    fun naturalPolicyNeverChoosesMoveBeyondConfiguredScoreLoss() {
        val state = GameState()
        val legalMoves = state.legalMoves.toList()
        val candidates = listOf(
            OpponentMoveCandidate(legalMoves[0], 10),
            OpponentMoveCandidate(legalMoves[1], -21),
            OpponentMoveCandidate(legalMoves[2], -22),
            OpponentMoveCandidate(legalMoves[3], -30),
        )

        val selected = OpponentWeightedMoveSelectionPolicy(profile()) { 0.99 }
            .select(OpponentDecisionContext(state, candidates))

        assertEquals(candidates[0].move, selected)
    }

    @Test
    fun lowScoreLossProfileFiltersCatastrophicMoves() {
        val state = GameState()
        val legalMoves = state.legalMoves.toList()
        val candidates = listOf(
            OpponentMoveCandidate(legalMoves[0], 10),
            OpponentMoveCandidate(legalMoves[1], 5),
            OpponentMoveCandidate(legalMoves[2], 1),
            OpponentMoveCandidate(legalMoves[3], 0),
        )

        val selected = OpponentWeightedMoveSelectionPolicy(profile().copy(openingMaxScoreLoss = 8, endgameMaxScoreLoss = 4)) { 0.99 }
            .select(OpponentDecisionContext(state, candidates))

        assertEquals(candidates[1].move, selected)
    }

    @Test
    fun allAllowedStrengthsEvaluateCandidates() = runBlocking {
        val provider = RecordingProvider()
        val engine = OpponentAiEngine(provider)

        (1..4).forEach { strength ->
            val personality = personality()
            val config = OpponentAiConfig(edaxLevel = strength, personality = personality)
            val result = engine.chooseMove(GameState(), config, asset())
            assertEquals(true, result.move in GameState().legalMoves)
            assertEquals(OpponentAiPersonalityId.NATURAL, result.personalityId)
            assertEquals(10, result.opponentBestScore)
            assertTrue(result.targetThinkTimeMs > 0L)
        }

        assertEquals(listOf(1, 2, 3, 4), provider.edaxLevels)
    }

    @Test
    fun oneLegalMoveIsSelectedWithoutCandidateEvaluationAndUsesForcedMoveTiming() = runBlocking {
        val state = GameState(
            board = Board.fromRows(listOf("WB......") + List(7) { "........" }),
            currentPlayer = Disc.WHITE,
        )
        val provider = RecordingProvider()

        val result = OpponentAiEngine(provider).chooseMove(
            state,
            OpponentAiConfig(2, personality()),
            asset(),
        )

        assertEquals(state.legalMoves.single(), result.move)
        assertEquals(160L, result.targetThinkTimeMs)
        assertEquals(OpponentTensionLevel.CALM, result.tensionLevel)
        assertNull(result.opponentBestScore)
        assertEquals(emptyList(), provider.edaxLevels)
    }

    @Test
    fun configKeepsEdaxStrengthAndPersonalityIndependent() = runBlocking {
        val personality = OpponentAiPersonality(
            id = OpponentAiPersonalityId.NATURAL,
            moveSelectionPolicy = OpponentMoveSelectionPolicy { context -> context.rankedCandidates.last().move },
            thinkTimePolicy = OpponentThinkTimePolicy { _, _ -> 777L },
            tensionPolicy = OpponentTensionPolicy { OpponentTensionLevel.CRITICAL },
        )
        val provider = RecordingProvider()
        val config = OpponentAiConfig(edaxLevel = 3, personality = personality)

        val result = OpponentAiEngine(provider).chooseMove(GameState(), config, asset())

        assertEquals(GameState().legalMoves.last(), result.move)
        assertEquals(777L, result.targetThinkTimeMs)
        assertEquals(OpponentTensionLevel.CRITICAL, result.tensionLevel)
        assertEquals(listOf(3), provider.edaxLevels)
    }

    @Test
    fun adaptiveThinkingTakesLongerForAmbiguousRiskyAndNonBestDecisions() {
        val policy = OpponentAdaptiveThinkTimePolicy(
            OpponentAdaptiveThinkTimeProfile(
                baseMs = 400L,
                forcedMoveMs = 100L,
                ambiguousGapThreshold = 2,
                ambiguousBonusMs = 100L,
                riskyBestScoreThreshold = 3,
                riskyChoiceBonusMs = 200L,
                allNegativeBonusMs = 300L,
                manyMovesThreshold = 8,
                manyMovesBonusMs = 50L,
                nonBestChoiceBonusMs = 80L,
                endgameStartPly = 44,
                endgameBonusMs = 60L,
                maxMs = 2_000L,
            ),
        )
        val state = GameState()
        val moves = state.legalMoves.toList()
        val risky = listOf(
            OpponentMoveCandidate(moves[0], 2),
            OpponentMoveCandidate(moves[1], 1),
            OpponentMoveCandidate(moves[2], -1),
            OpponentMoveCandidate(moves[3], -5),
        )
        val context = OpponentDecisionContext(state, risky)

        assertEquals(700L, policy.targetThinkTimeMs(context, moves[0]))
        assertEquals(780L, policy.targetThinkTimeMs(context, moves[1]))
    }

    @Test
    fun negativeAlternativesDoNotCauseHesitationWhenBestMoveIsClearlyGood() {
        val policy = seriousPersonality().thinkTimePolicy
        val state = GameState()
        val moves = state.legalMoves.toList()
        val clear = listOf(
            OpponentMoveCandidate(moves[0], 12),
            OpponentMoveCandidate(moves[1], 8),
            OpponentMoveCandidate(moves[2], -2),
            OpponentMoveCandidate(moves[3], -15),
        )

        val target = policy.targetThinkTimeMs(OpponentDecisionContext(state, clear), moves[0])

        assertEquals(500L, target)
    }

    @Test
    fun allNegativePositionAddsMoreHesitation() {
        val policy = personality().thinkTimePolicy
        val state = GameState()
        val moves = state.legalMoves.toList()
        val candidates = listOf(
            OpponentMoveCandidate(moves[0], -1),
            OpponentMoveCandidate(moves[1], -2),
            OpponentMoveCandidate(moves[2], -4),
            OpponentMoveCandidate(moves[3], -8),
        )

        val target = policy.targetThinkTimeMs(OpponentDecisionContext(state, candidates), moves[0])

        assertEquals(1_060L, target)
    }

    @Test
    fun adaptiveTensionLeavesClearlyGoodPositionCalm() {
        val state = GameState()
        val moves = state.legalMoves.toList()
        val candidates = listOf(
            OpponentMoveCandidate(moves[0], 12),
            OpponentMoveCandidate(moves[1], 8),
            OpponentMoveCandidate(moves[2], -2),
            OpponentMoveCandidate(moves[3], -15),
        )

        val tension = OpponentAdaptiveTensionPolicy().evaluate(OpponentDecisionContext(state, candidates))

        assertEquals(OpponentTensionLevel.CALM, tension)
    }

    @Test
    fun adaptiveTensionMarksAmbiguousAllNegativeEndgameCritical() {
        val state = GameState(ply = 44)
        val moves = state.legalMoves.toList()
        val candidates = listOf(
            OpponentMoveCandidate(moves[0], -1),
            OpponentMoveCandidate(moves[1], -2),
            OpponentMoveCandidate(moves[2], -4),
            OpponentMoveCandidate(moves[3], -8),
        )

        val tension = OpponentAdaptiveTensionPolicy().evaluate(OpponentDecisionContext(state, candidates))

        assertEquals(OpponentTensionLevel.CRITICAL, tension)
    }

    @Test
    fun invalidOpponentEdaxStrengthIsRejected() {
        assertFalse(runCatching { OpponentAiConfig(5, seriousPersonality()) }.isSuccess)
        assertFalse(runCatching { OpponentAiConfig(8, seriousPersonality()) }.isSuccess)
    }

    private fun initialCandidates(): List<OpponentMoveCandidate> = rankedCandidates(GameState())

    private fun rankedCandidates(position: GameState): List<OpponentMoveCandidate> =
        position.legalMoves.mapIndexed { index, move -> OpponentMoveCandidate(move, 10 - index) }

    private fun asset() = OfficialEvaluationAsset("standard/eval.dat", "a".repeat(64))

    private fun profile() = OpponentWeightedMoveProfile(
        listOf(0.05) + List(7) { 0.95 / 7 }, listOf(0.10) + List(7) { 0.90 / 7 },
        listOf(0.20) + List(7) { 0.80 / 7 }, 30, 18,
    )

    private fun personality() = OpponentAiPersonality(
        OpponentAiPersonalityId.NATURAL, OpponentWeightedMoveSelectionPolicy(profile()) { 0.5 },
        OpponentAdaptiveThinkTimePolicy(OpponentAdaptiveThinkTimeProfile(
            520, 160, 2, 180, 3, 220, 360, 8, 100, 120, 44, 80, maxMs = 1300,
        )), OpponentAdaptiveTensionPolicy(),
    )

    private inner class RecordingProvider : OpponentCandidateProvider {
        val edaxLevels = mutableListOf<Int>()

        override suspend fun evaluate(
            position: GameState,
            edaxLevel: Int,
            evaluationData: OfficialEvaluationAsset,
        ): OpponentCandidateResult {
            edaxLevels += edaxLevel
            return OpponentCandidateResult(rankedCandidates(position))
        }
    }

    private fun seriousPersonality(): OpponentAiPersonality = OpponentAiPersonality(
        id = OpponentAiPersonalityId.SERIOUS,
        moveSelectionPolicy = OpponentBestMovePolicy,
        thinkTimePolicy = OpponentAdaptiveThinkTimePolicy(
            OpponentAdaptiveThinkTimeProfile(
                baseMs = 500L,
                forcedMoveMs = 140L,
                ambiguousGapThreshold = 2,
                ambiguousBonusMs = 240L,
                riskyBestScoreThreshold = 3,
                riskyChoiceBonusMs = 180L,
                allNegativeBonusMs = 300L,
                manyMovesThreshold = 8,
                manyMovesBonusMs = 120L,
                nonBestChoiceBonusMs = 0L,
                endgameStartPly = 44,
                endgameBonusMs = 120L,
                maxMs = 1_300L,
            ),
        ),
        tensionPolicy = OpponentAdaptiveTensionPolicy(),
    )
}
