package com.example.othello

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.designsystem.OthelloTheme
import com.example.othello.events.RealEventUiState
import com.example.othello.home.HomeRoute
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import com.example.othello.startup.AppContentLoader
import java.util.Locale
import org.junit.Rule
import org.junit.Test

class HomeNavigationAndroidTest {
    @get:Rule val composeRule = createComposeRule()

    private fun openHome(entry: Int): Context {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(Locale.JAPAN)
        }
        val localizedContext = context.createConfigurationContext(configuration)
        val choiceLabel = localizedContext.getString(entry)

        val loader = AppContentLoader(
            { OpponentPackSnapshot(emptyList()) },
            { com.example.othello.analysis.api.OfficialEvaluationAsset("fixture", "a".repeat(64)) },
            { RealEventUiState.Loaded(emptyList()) },
            { _, error -> throw error },
        )
        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides configuration,
            ) {
                OthelloTheme {
                    HomeRoute(loader)
                }
            }
        }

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
        Espresso.pressBack()
        composeRule.onNodeWithText(study).assertIsDisplayed()

        composeRule.onNodeWithText(twoPlayer).performScrollTo().performClick()
        composeRule.onNodeWithText(context.getString(R.string.back)).performClick()
        composeRule.onNodeWithText(study).assertIsDisplayed()
        Espresso.pressBack()
        composeRule.onNodeWithContentDescription(entry).assertExists()
    }
}
