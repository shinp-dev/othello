package com.example.othello.opponents.match

import kotlin.test.assertEquals
import org.junit.Test

class OpponentMatchOutcomeContractTest {
    @Test
    fun presentationOutcomeEnumCoversWinLossAndDraw() {
        assertEquals(
            listOf("WIN", "LOSS", "DRAW"),
            OpponentMatchOutcome.entries.map { it.name },
        )
    }
}
