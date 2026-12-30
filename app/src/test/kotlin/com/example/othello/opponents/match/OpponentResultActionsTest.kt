package com.example.othello.opponents.match

import kotlin.test.assertEquals
import org.junit.Test

class OpponentResultActionsTest {
    @Test
    fun lossLeadsToRetry() {
        val actions = opponentResultActions(
            OpponentMatchResult(outcome = OpponentMatchOutcome.LOSS),
        )

        assertEquals(OpponentResultAction.RETRY, actions.primary)
        assertEquals(OpponentResultAction.CHOOSE_OPPONENT, actions.secondary)
    }

    @Test
    fun drawLeadsToRetry() {
        val actions = opponentResultActions(
            OpponentMatchResult(outcome = OpponentMatchOutcome.DRAW),
        )

        assertEquals(OpponentResultAction.RETRY, actions.primary)
        assertEquals(OpponentResultAction.CHOOSE_OPPONENT, actions.secondary)
    }

    @Test
    fun winReturnsToPhotobookOrRematch() {
        val actions = opponentResultActions(
            OpponentMatchResult(outcome = OpponentMatchOutcome.WIN),
        )

        assertEquals(OpponentResultAction.CHOOSE_OPPONENT, actions.primary)
        assertEquals(OpponentResultAction.REMATCH, actions.secondary)
    }
}
