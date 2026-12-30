package com.example.othello.board

import com.example.othello.designsystem.ChanrivaColors
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.Test

class StudyEvaluationColorTest {
    @Test
    fun negativeScoresKeepTheirSignColorEvenWhenBest() {
        assertEquals(ChanrivaColors.negativeEvaluation, evaluationColor(-1, isBestMove = true))
        assertEquals(ChanrivaColors.negativeEvaluation, evaluationColor(-64, isBestMove = false))
        assertNotEquals(ChanrivaColors.studyBlue, ChanrivaColors.negativeEvaluation)
    }

    @Test
    fun neutralAndPositiveScoresUseBlueOnlyForBestMoves() {
        for (score in listOf(0, 1, 64)) {
            assertEquals(ChanrivaColors.studyBlue, evaluationColor(score, isBestMove = true))
            assertEquals(ChanrivaColors.textPrimary, evaluationColor(score, isBestMove = false))
        }
        assertEquals(ChanrivaColors.textPrimary, evaluationColor(null, isBestMove = false))
    }
}
