package com.example.othello

import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class AnalysisSettingsEntryPointContractTest {
    private val main = source("study/StudyRoute.kt")
    private val review = source("study/review/GameReviewScreen.kt")
        .substringAfter("internal fun GameReviewScreen(")
        .substringBefore("if (showMemoDialog)")
    private val positionReview = source("study/position/PositionReviewScreen.kt")
        .substringAfter("internal fun PositionReviewScreen(")
    private val theoryExploration = source("study/theory/TheoryExplorationScreen.kt")
        .substringAfter("private fun TheoryExplorationContent(")
    private val commonSettings = source("study/settings/CommonSettingsScreen.kt")
        .substringAfter("internal fun CommonSettingsScreen(")

    @Test
    fun missingEvaluationDataShowsTheExistingAnalysisSettingsEntryPoint() {
        assertEvaluationSettingsEntryPoint(review, "status")
        assertEvaluationSettingsEntryPoint(positionReview, "dataStatus")
        assertEvaluationSettingsEntryPoint(theoryExploration, "dataStatus")
    }

    @Test
    fun configuredEvaluationDataDoesNotShowAnUnnecessaryEntryPoint() {
        listOf(review, positionReview, theoryExploration).forEach { screen ->
            assertFalse("else R.string.open_analysis_settings" in screen)
            assertFalse("openingBook == null" in screen.substringBefore("R.string.open_analysis_settings"))
        }
    }

    @Test
    fun entryPointsReuseTheExistingSettingsScreenAndReturnToTheirSources() {
        assertTrue("StudyDestination.COMMON_SETTINGS -> CommonSettingsScreen(" in main)
        assertFalse("downloadOfficialEvaluationData" in commonSettings)
        assertTrue("manager.selectEvaluationData" in commonSettings)
        assertTrue("officialOnly = initialReview != null" in main)
        assertTrue("dataManager.analysisSettings(reviewSettings, officialOnly)" in review)
        assertTrue("!officialOnly && status.evaluationData == null" in review)
        assertTrue("R.string.choose_eval" in commonSettings)

        listOf(
            "StudyDestination.REVIEW",
            "StudyDestination.POSITION_REVIEW",
            "StudyDestination.THEORY_EXPLORATION",
        ).forEach { sourceDestination ->
            val branch = main.substringAfter("$sourceDestination ->").substringBefore("\n                StudyDestination.")
            assertTrue("onOpenCommonSettings = ::openCommonSettings" in branch)
            assertTrue("commonSettingsBackDestination = destination" in main)
        }
    }

    @Test
    fun entryPointCopyIsLocalizedInEnglishAndJapanese() {
        val english = File("src/main/res/values/strings.xml").readText()
        val japanese = File("src/main/res/values-ja/strings.xml").readText()

        assertTrue("<string name=\"open_analysis_settings\">Open analysis settings</string>" in english)
        assertTrue("<string name=\"open_analysis_settings\">解析設定を開く</string>" in japanese)
    }

    private fun assertEvaluationSettingsEntryPoint(screen: String, statusName: String) {
        val entryPoint = screen.substringAfter("$statusName.evaluationData == null) {")
            .substringBefore("}\n")

        assertTrue("onClick = onOpenCommonSettings" in entryPoint)
        assertTrue("R.string.open_analysis_settings" in entryPoint)
    }

    private fun source(name: String): String =
        File("src/main/kotlin/com/example/othello/$name").readText().replace("\r\n", "\n")
}
