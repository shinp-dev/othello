package com.example.othello.tips

import com.example.othello.game.MoveOutcome
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class WinningTipsTest {
    @Test
    fun tipsAreGroupedIntoFourBasicThreeStepUpAndTwoExpertItems() {
        assertEquals(9, winningTips.size)
        assertEquals(4, winningTips.count { it.tier == WinningTipTier.BASIC })
        assertEquals(3, winningTips.count { it.tier == WinningTipTier.STEP_UP })
        assertEquals(2, winningTips.count { it.tier == WinningTipTier.EXPERT })
        assertEquals(winningTips.size, winningTips.map { it.id }.toSet().size)
    }

    @Test
    fun everyBoardFixtureReplaysAsALegalGamePosition() {
        winningTips.forEach { tip ->
            val state = tipStateFor(tip.boardExample.moves)
            assertTrue(state.ply >= tip.boardExample.moves.size)
            (tip.boardExample.focusSquares + tip.boardExample.warningSquares).forEach { square ->
                tipPosition(square)
            }
        }
    }

    @Test
    fun takeLessExampleReallyComparesOneFlipWithFourFlips() {
        val tip = winningTips.single { it.id == "take-less-early" }
        val startingState = tipStateFor(tip.boardExample.moves)
        val options = takeLessTipComparison(tip.boardExample.moves)
        val quiet = options.getValue(TakeLessTipMove.FEW)
        val greedy = options.getValue(TakeLessTipMove.MANY)

        assertEquals(1, quiet.flipped.size)
        assertEquals(4, greedy.flipped.size)
        listOf(quiet, greedy).forEach { result ->
            assertEquals(startingState.ply + 1, result.state.ply)
            assertEquals(startingState.currentPlayer.opponent(), result.state.currentPlayer)
            assertTrue(tipPosition(result.move.notation) in startingState.legalMoves)
        }
        assertEquals(setOf("h1", "g3", "f5").map(::tipPosition).toSet(), quiet.state.legalMoves)
        assertEquals(setOf("h1", "b2", "d2", "e2", "f2", "f4").map(::tipPosition).toSet(), greedy.state.legalMoves)
    }

    @Test
    fun mobilityExampleLeavesFourMovesInsteadOfNine() {
        val tip = winningTips.single { it.id == "limit-mobility" }
        val state = tipStateFor(tip.boardExample.moves)
        val constrained = state.play(tipPosition("f4")) as MoveOutcome.Played
        val open = state.play(tipPosition("d6")) as MoveOutcome.Played

        assertEquals(4, constrained.state.legalMoves.size)
        assertEquals(9, open.state.legalMoves.size)
    }

    @Test
    fun xSquareExampleHandsTheCornerToTheOpponent() {
        val tip = winningTips.single { it.id == "avoid-x-square" }
        val state = tipStateFor(tip.boardExample.moves)
        val xMove = state.play(tipPosition("b2")) as MoveOutcome.Played

        assertTrue(tipPosition("a1") in xMove.state.legalMoves)
    }

    @Test
    fun cornerExampleUsesARealLegalCornerAndStableExampleHasItOccupied() {
        val cornerTip = winningTips.single { it.id == "corners" }
        val beforeCorner = tipStateFor(cornerTip.boardExample.moves)
        assertTrue(tipPosition("a8") in beforeCorner.legalMoves)

        val stableTip = winningTips.single { it.id == "stable-discs" }
        val afterCorner = tipStateFor(stableTip.boardExample.moves)
        assertTrue(tipPosition("a8") !in afterCorner.legalMoves)
    }
}
