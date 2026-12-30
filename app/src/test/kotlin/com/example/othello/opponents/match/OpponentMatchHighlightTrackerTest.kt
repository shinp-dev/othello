package com.example.othello.opponents.match

import com.example.othello.analysis.api.OpponentTensionLevel
import kotlin.test.assertEquals
import org.junit.Test

class OpponentMatchHighlightTrackerTest {
    @Test
    fun criticalWinWithoutClearAiLeadBecomesClutch() {
        val tracker = OpponentMatchHighlightTracker()
        tracker.recordDecision(OpponentTensionLevel.CRITICAL, opponentBestScore = 2)

        assertEquals(
            OpponentWinHighlight.CLUTCH,
            tracker.classify(humanWon = true, undoUsed = false),
        )
    }

    @Test
    fun winAfterAiWasClearlyAheadBecomesComeback() {
        val tracker = OpponentMatchHighlightTracker()
        tracker.recordDecision(OpponentTensionLevel.CALM, opponentBestScore = 8)

        assertEquals(
            OpponentWinHighlight.COMEBACK,
            tracker.classify(humanWon = true, undoUsed = false),
        )
    }

    @Test
    fun comebackTakesPriorityOverClutch() {
        val tracker = OpponentMatchHighlightTracker()
        tracker.recordDecision(OpponentTensionLevel.CRITICAL, opponentBestScore = 10)

        assertEquals(
            OpponentWinHighlight.COMEBACK,
            tracker.classify(humanWon = true, undoUsed = false),
        )
    }

    @Test
    fun undoAndLossNeverEarnSpecialWinHighlight() {
        val tracker = OpponentMatchHighlightTracker()
        tracker.recordDecision(OpponentTensionLevel.CRITICAL, opponentBestScore = 20)

        assertEquals(
            OpponentWinHighlight.NONE,
            tracker.classify(humanWon = true, undoUsed = true),
        )
        assertEquals(
            OpponentWinHighlight.NONE,
            tracker.classify(humanWon = false, undoUsed = false),
        )
    }

    @Test
    fun resetClearsAccumulatedMatchSignals() {
        val tracker = OpponentMatchHighlightTracker()
        tracker.recordDecision(OpponentTensionLevel.CRITICAL, opponentBestScore = 20)
        tracker.reset()

        assertEquals(
            OpponentWinHighlight.NONE,
            tracker.classify(humanWon = true, undoUsed = false),
        )
    }
}
