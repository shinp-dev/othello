package com.example.othello

import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class GuiInformationArchitectureContractTest {
    private val main = File("src/main/kotlin/com/example/othello/study/StudyRoute.kt").readText()
    private val board = File("src/main/kotlin/com/example/othello/board/CoordinateBoard.kt").readText()
    private val analysis = File("src/main/kotlin/com/example/othello/study/settings/MatchSettingsScreen.kt").readText() +
        File("src/main/kotlin/com/example/othello/study/settings/ReviewSettingsScreen.kt").readText() +
        File("src/main/kotlin/com/example/othello/study/settings/CommonSettingsScreen.kt").readText() +
        File("src/main/kotlin/com/example/othello/study/about/AppInfoScreens.kt").readText()
    private val topLevel = File("src/main/kotlin/com/example/othello/study/about/MoreScreen.kt").readText()
    private val deep = File("src/main/kotlin/com/example/othello/study/StudyHomeScreen.kt").readText()
    private val positionReview = File("src/main/kotlin/com/example/othello/study/position/PositionReviewScreen.kt").readText()
    private val theoryExploration = File("src/main/kotlin/com/example/othello/study/theory/TheoryExplorationScreen.kt").readText()
    private val theoryBoardText = File("src/main/kotlin/com/example/othello/board/BoardTextSettings.kt").readText()

    @Test
    fun deepHomeKeepsPlayReviewAndSettingsWithoutRetiredFeatures() {
        assertTrue("PaperPageHeader(appString(R.string.study_home_title), onBack)" in deep)
        assertTrue("R.string.more" in deep)
        assertTrue("onRetryFailedLocalRecords" in deep)
        assertFalse("R.string.play_against_ai" in deep)
        assertTrue("R.string.two_player_match" in deep)
        assertTrue("R.string.position_review" in deep)
        assertTrue("R.string.theory_exploration" in deep)
        assertTrue("R.string.game_records" in deep)
        assertTrue("R.string.match_settings" in deep)
        assertTrue("R.string.review_settings" in deep)
        assertTrue("R.string.common_settings" in deep)
        assertFalse("onClick = null" in deep)
        assertFalse("R.string.play_online" in deep)
        assertFalse("R.string.online_records" in deep)
        assertFalse("R.string.research_participation" in deep)
    }

    @Test
    fun deepModeHasNoBottomTabBarAndScoreHeaderKeepsModeOutOfTheFourthColumn() {
        val studyBody = main
        val score = File("src/main/kotlin/com/example/othello/board/MatchBoard.kt").readText().substringAfter("internal fun ScoreHeader(game:")
        assertFalse("ChanrivaBottomNavigation(" in studyBody)
        assertTrue("ScoreHeader(viewState.game)" in File("src/main/kotlin/com/example/othello/study/twoplayer/TwoPlayerMatchScreen.kt").readText())
        assertFalse("status: String?" in score)
        assertFalse("AI対局" in score)
        assertFalse("ローカル" in score)
    }

    @Test
    fun coordinateBoardBalancesAllFourGutters() {
        assertTrue(board.count { it == 'G' } > 0)
        assertTrue(board.contains("Spacer(Modifier.width(CoordinateGutter))"))
        assertTrue(board.contains("Spacer(Modifier.weight(1f))"))
    }

    @Test
    fun settingsAndDataActionsUseTheNewHierarchy() {
        assertFalse(analysis.contains("R.string.ai_match_settings"))
        assertTrue(analysis.contains("R.string.match_settings"))
        assertTrue(analysis.contains("if (status.reviewOverride != null)"))
        assertTrue(analysis.contains("R.string.delete_eval_use_shared"))
        assertTrue(analysis.contains("if (status.openingBook != null)"))
        assertTrue(analysis.contains("R.string.delete_eval_confirm_text"))
        assertTrue(analysis.contains("R.string.delete_book_confirm_text"))
        assertFalse(analysis.contains("詳しい説明を見る"))
        assertTrue(analysis.contains("R.string.choose_book"))
    }

    @Test
    fun webRowsAreMarked() {
        val components = File("../core/designsystem/src/main/java/com/example/othello/designsystem/ChanrivaComponents.kt").readText()
        assertTrue(components.contains("trailingLabel: String?"))
        assertTrue(analysis.contains("R.string.edax_about"))
        assertTrue(analysis.contains("trailingLabel = \"Web\""))
    }

    @Test
    fun privacyAndEdaxLinksLiveAtTheEndOfAboutScreen() {
        assertFalse(topLevel.contains("R.string.privacy_policy"))
        assertTrue(analysis.indexOf("R.string.official_site") < analysis.indexOf("R.string.source_code"))
        assertTrue(analysis.indexOf("R.string.source_code") < analysis.indexOf("R.string.privacy_policy"))
        assertTrue(analysis.indexOf("R.string.privacy_policy") < analysis.indexOf("R.string.edax_about"))
        assertTrue(analysis.indexOf("R.string.edax_about") < analysis.indexOf("R.string.oss_licenses"))
        assertTrue(analysis.indexOf("R.string.edax_about") < analysis.indexOf("R.string.edax_disclaimer"))
        assertTrue(analysis.contains("fontSize = 11.sp"))
        assertTrue(analysis.contains("color = MaterialTheme.colorScheme.primary"))
        assertFalse(analysis.contains("Text(appString(R.string.app_name), style = MaterialTheme.typography.labelLarge"))
    }

    @Test
    fun deepNavigationKeepsPositionAndTheoryWorkspacesIndependent() {
        assertTrue(positionReview.contains("PositionReviewStore"))
        assertTrue(positionReview.contains("PositionReviewSession"))
        assertFalse(positionReview.contains("LocalGameRecord"))
        assertFalse(positionReview.contains("ResearchReviewPanel"))
        assertFalse(positionReview.contains("ResearchPositionRepository"))
        assertTrue("onPositionReview = { destination = StudyDestination.POSITION_REVIEW_HOME }" in main)
        assertTrue("onTheoryExploration = { destination = StudyDestination.THEORY_EXPLORATION }" in main)
        assertTrue("onGameRecords = { destination = StudyDestination.GAME_RECORDS }" in main)
        assertFalse("onOnlineStart =" in main.substringAfter("StudyHomeScreen(")
            .substringBefore("StudyDestination.THEORY_EXPLORATION ->"))
    }

    @Test
    fun positionReviewAutomaticallyAnalyzesAndHasNoManualAnalysisButton() {
        val screen = positionReview.substringAfter("internal fun PositionReviewScreen(")

        assertTrue(screen.contains("analysisCoordinator.begin(state, settings)"))
        assertTrue(screen.contains("analysisCoordinator.complete(request, session.current, currentSettings, analyzed)"))
        assertTrue(screen.contains("analysisCoordinator.invalidate()"))
        assertTrue(screen.contains("engine.cancel()"))
        assertTrue(screen.contains("result = null"))
        assertFalse(screen.contains("R.string.analyze_all_legal_moves"))
        assertFalse(screen.contains("R.string.cancel_analysis"))
    }

    @Test
    fun theoryExplorationIsDedicatedAutomaticAndRegistryDriven() {
        assertTrue(theoryExploration.contains("TheoryExplorationSession"))
        assertTrue(theoryExploration.contains("TheoryMetricRegistry.definitions"))
        assertTrue(theoryExploration.contains("TheoryMetricEvaluator.evaluateAll(state)"))
        assertTrue(theoryExploration.contains("analysisCoordinator.begin(state, settings)"))
        assertTrue(theoryExploration.contains("analysisCoordinator.complete(request, session.current, currentSettings, analyzed)"))
        assertTrue(theoryExploration.contains("analysisCoordinator.invalidate()"))
        assertTrue(theoryExploration.contains("engine.cancel()"))
        assertTrue(theoryExploration.contains("result = null"))
        assertTrue(theoryBoardText.indexOf("text = edaxText") < theoryBoardText.indexOf("text = metricText"))
        assertFalse(theoryExploration.contains("PositionReviewSession"))
        assertFalse(theoryExploration.contains("GameReviewScreen"))
        assertFalse(theoryExploration.contains("LocalGameRecord"))
        assertFalse(theoryExploration.contains("save_position_review"))
        assertFalse(theoryExploration.contains("analyze_all_legal_moves"))

        val analysisEffect = theoryExploration.substringAfter("private fun TheoryExplorationContent(")
            .substringAfter("LaunchedEffect(")
            .substringBefore("DisposableEffect(")
        assertFalse(analysisEffect.contains("selectedMetric.id"))
        assertFalse(analysisEffect.contains("selectedMetricId"))
    }
}
