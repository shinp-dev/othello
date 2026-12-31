package com.example.othello

import android.content.Context
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.board.ActiveMatches
import com.example.othello.designsystem.OthelloTheme
import com.example.othello.events.RealEventUiState
import com.example.othello.home.HomeRoute
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import com.example.othello.startup.AppContentLoader
import java.util.Locale
import org.junit.Rule
import org.junit.Test

class HomeNavigationAndroidTest {
    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var matches: ActiveMatches
    private lateinit var loader: AppContentLoader
    private lateinit var localizedContext: Context

    private fun attachHome() {
        composeRule.activityRule.scenario.onActivity { activity ->
            matches = ViewModelProvider(activity)[ActiveMatches::class.java]
            activity.setContent {
                CompositionLocalProvider(
                    LocalContext provides localizedContext,
                    LocalConfiguration provides localizedContext.resources.configuration,
                ) {
                    OthelloTheme { HomeRoute(loader, matches) }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun openHome(entry: Int): Context {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        localizedContext = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply { setLocale(Locale.JAPAN) },
        )
        val choiceLabel = localizedContext.getString(entry)
        loader = AppContentLoader(
            { OpponentPackSnapshot(listOf(opponentUiFixture())) },
            { com.example.othello.analysis.api.OfficialEvaluationAsset("fixture", "a".repeat(64)) },
            { RealEventUiState.Loaded(emptyList()) },
            { _, error -> throw error },
        )
        attachHome()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithContentDescription(choiceLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(choiceLabel).performScrollTo().performClick()
        return localizedContext
    }

    @Test fun eventsReturnToHome() {
        val context = openHome(R.string.enjoy_together_accessibility)
        val choiceLabel = context.getString(R.string.enjoy_together_accessibility)
        composeRule.onNodeWithText(context.getString(R.string.real_event)).assertExists()
        Espresso.pressBack()
        composeRule.onNodeWithContentDescription(choiceLabel).assertExists()
    }

    @Test fun systemAndScreenBackReturnFromTwoPlayerToStudyBeforeHome() {
        val context = openHome(R.string.enjoy_deeply_accessibility)
        val entry = context.getString(R.string.enjoy_deeply_accessibility)
        val study = context.getString(R.string.study_home_title)
        val twoPlayer = context.getString(R.string.two_player_match)

        composeRule.onNodeWithText(twoPlayer).performScrollTo().performClick()
        composeRule.onNodeWithText(study).assertDoesNotExist()
        val board = composeRule.runOnIdle {
            val match = checkNotNull(matches.twoPlayer)
            repeat(3) { check(match.play(match.viewState.game.legalMoves.first())) }
            match.viewState
        }
        composeRule.activityRule.scenario.recreate()
        attachHome()
        composeRule.runOnIdle { check(matches.twoPlayer?.viewState == board) }
        composeRule.onNodeWithText(context.getString(R.string.undo_move)).performScrollTo().performClick()
        composeRule.runOnIdle { check(matches.twoPlayer?.viewState?.moves?.size == 2) }
        Espresso.pressBack()
        composeRule.onNodeWithText(study).assertIsDisplayed()

        composeRule.onNodeWithText(twoPlayer).performScrollTo().performClick()
        composeRule.runOnIdle { check(checkNotNull(matches.twoPlayer).viewState.moves.isEmpty()) }
        composeRule.onNodeWithText(context.getString(R.string.back)).performClick()
        composeRule.onNodeWithText(study).assertIsDisplayed()
        Espresso.pressBack()
        composeRule.onNodeWithContentDescription(entry).assertExists()
    }

    @Test fun recreationRestoresTheSameOpponentAndUndoHistory() {
        val context = openHome(R.string.enjoy_casually_accessibility)
        composeRule.onNodeWithTag("photobook-open-animal.chick").performScrollTo().performClick()
        val session = composeRule.runOnIdle {
            val game = checkNotNull(matches.opponent)
            // Complete both moves in one frame. This test needs no native engine or download.
            val match = game.controller
            check(match.play(match.viewState.game.legalMoves.first()))
            val reply = checkNotNull(match.beginAiTurn())
            check(match.playAiMove(reply, reply.position.legalMoves.first()))
            game
        }
        composeRule.activityRule.scenario.recreate()
        attachHome()
        composeRule.onNodeWithTag("casual-ai-board").assertExists()
        composeRule.runOnIdle { check(matches.opponent === session) }
        composeRule.onNodeWithText(context.getString(R.string.undo_move)).performScrollTo().performClick()
        composeRule.runOnIdle {
            val board = session.controller.viewState
            check(board.moves.isEmpty() && board.undoUsed)
        }
    }
}
