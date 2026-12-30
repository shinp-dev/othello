package com.example.othello.board

import java.io.File
import kotlin.test.assertTrue
import org.junit.Test

class BoardTextWiringTest {
    private val analysis = File("src/main/kotlin/com/example/othello/study/settings/ReviewSettingsScreen.kt").readText()
    private val boardUi = File("src/main/kotlin/com/example/othello/board/CoordinateBoard.kt").readText()
    private val theory = File("src/main/kotlin/com/example/othello/study/theory/TheoryExplorationBoard.kt").readText()

    @Test
    fun reviewSettingsExposeBoardTextSizeControl() {
        val reviewSettings = analysis.substringAfter("internal fun ReviewSettingsScreen(")
        assertTrue("BoardTextSizeSetting()" in reviewSettings)
    }

    @Test
    fun sharedCoordinateBoardAppliesPersistedSizeToReviewEvaluationLabels() {
        assertTrue("BoardTextSettingsStore(context).textSize" in boardUi)
        assertTrue("lineCount = 1" in boardUi)
        assertTrue("labelSmall = inheritedTypography.labelSmall.copy" in boardUi)
    }

    @Test
    fun theoryBoardUsesPersistedSafeCandidateLabels() {
        val board = theory.substringAfter("internal fun TheoryExplorationBoard(")
        assertTrue("BoardTextSettingsStore(context).textSize" in board)
        assertTrue("TheoryBoardCandidateLabels(" in board)
    }
}
