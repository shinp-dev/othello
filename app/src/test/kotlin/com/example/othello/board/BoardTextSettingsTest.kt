package com.example.othello.board

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class BoardTextSettingsTest {
    @Test
    fun presetsKeepTheirTargetsWhenTheCellHasRoom() {
        assertEquals(10f, resolveBoardTextSizeSp(BoardTextSize.STANDARD, 48f, 1f), 0.001f)
        assertEquals(12f, resolveBoardTextSizeSp(BoardTextSize.LARGE, 48f, 1f), 0.001f)
        assertEquals(16f, resolveBoardTextSizeSp(BoardTextSize.EXTRA_LARGE, 48f, 1f), 0.001f)
    }

    @Test
    fun extraLargeClampsToKeepTwoLinesInsideTheCell() {
        val cellHeightDp = 40f
        val fontScale = 1.3f
        val resolved = resolveBoardTextSizeSp(
            BoardTextSize.EXTRA_LARGE,
            cellHeightDp,
            fontScale,
        )

        assertTrue(resolved < BoardTextSize.EXTRA_LARGE.targetSp)
        val occupiedHeightDp = resolved * BOARD_LINE_HEIGHT_FACTOR * 2f * fontScale
        assertTrue(occupiedHeightDp <= cellHeightDp - 4f + 0.001f)
    }

    @Test
    fun oneLineReviewEvaluationCanUseTheSameExtraLargeTarget() {
        assertEquals(
            16f,
            resolveBoardTextSizeSp(
                BoardTextSize.EXTRA_LARGE,
                cellHeightDp = 40f,
                fontScale = 1.3f,
                lineCount = 1,
            ),
            0.001f,
        )
    }

    @Test
    fun missingOrUnknownStoredValueFallsBackToLarge() {
        assertEquals(BoardTextSize.LARGE, BoardTextSize.fromStoredValue("unexpected"))
        assertEquals(BoardTextSize.LARGE, BoardTextSize.fromStoredValue(null))
    }
}
