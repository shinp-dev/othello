package com.example.othello.opponents.match

import com.example.othello.analysis.api.OpponentTensionLevel

internal enum class OpponentWinHighlight {
    NONE,
    CLUTCH,
    COMEBACK,
}

/**
 * Tracks match highlights for the result dialog and sound effects.
 *
 * COMEBACK is intentionally conservative: it requires Edax to have seen the AI at least
 * [COMEBACK_SCORE_THRESHOLD] discs ahead on one of its evaluated turns and the human to
 * still win without using Undo.
 *
 * CLUTCH is used when the match reached a CRITICAL presentation state but never crossed
 * the comeback threshold.
 */
internal class OpponentMatchHighlightTracker {
    private var criticalSeen = false
    private var opponentClearlyAheadSeen = false

    fun recordDecision(
        tension: OpponentTensionLevel,
        opponentBestScore: Int?,
    ) {
        if (tension == OpponentTensionLevel.CRITICAL) criticalSeen = true
        if (opponentBestScore != null && opponentBestScore >= COMEBACK_SCORE_THRESHOLD) {
            opponentClearlyAheadSeen = true
        }
    }

    fun classify(
        humanWon: Boolean,
        undoUsed: Boolean,
    ): OpponentWinHighlight {
        if (!humanWon || undoUsed) return OpponentWinHighlight.NONE
        return when {
            opponentClearlyAheadSeen -> OpponentWinHighlight.COMEBACK
            criticalSeen -> OpponentWinHighlight.CLUTCH
            else -> OpponentWinHighlight.NONE
        }
    }

    fun reset() {
        criticalSeen = false
        opponentClearlyAheadSeen = false
    }

    private companion object {
        const val COMEBACK_SCORE_THRESHOLD = 8
    }
}
