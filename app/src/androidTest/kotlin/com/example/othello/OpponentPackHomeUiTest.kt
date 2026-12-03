package com.example.othello

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.designsystem.OthelloTheme
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class OpponentPackHomeUiTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun threeHomeCardsOpenTheirMatchingDestinations() {
        val animals = opponentUiFixture("animal")
        val king = opponentUiFixture("lione-boss")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var selected: String? = null
        var tipsOpened = false
        composeRule.setContent {
            OthelloTheme {
                StandardHomeScreen(
                    opponents = OpponentPackSnapshot(listOf(animals, king)),
                    onPackSelected = { selected = it },
                    onWinningTips = { tipsOpened = true },
                )
            }
        }
        composeRule.onNodeWithText(context.getString(R.string.standard_home_animals_title)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals("animal", selected) }
        composeRule.onNodeWithText(context.getString(R.string.standard_home_king_title)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals("lione-boss", selected) }
        composeRule.onNodeWithText(context.getString(R.string.standard_winning_tips_title)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(true, tipsOpened) }
    }

    @Test fun additionalCatalogPackIsDiscoveredAndSelectable() {
        val animals = opponentUiFixture("animal")
        val newPack = animals.copy(definition = animals.definition.copy(
            id = "future-pack",
            title = OpponentText(mapOf("en" to "Additional catalog pack")),
            home = OpponentHomePlacement(OpponentHomeSection.CHALLENGES, OpponentHomeStyle.COMPACT, 20),
        ))
        val unavailable = newPack.copy(definition = newPack.definition.copy(
            id = "expired-pack",
            title = OpponentText(mapOf("en" to "Expired catalog pack")),
            availableUntil = Instant.EPOCH,
        ))
        var selected: String? = null
        composeRule.setContent {
            OthelloTheme {
                StandardHomeScreen(
                    opponents = OpponentPackSnapshot(listOf(unavailable, newPack, animals)),
                    onPackSelected = { selected = it },
                    onWinningTips = {},
                )
            }
        }
        composeRule.onNodeWithText("Expired catalog pack").assertDoesNotExist()
        composeRule.onNodeWithText("Additional catalog pack").performScrollTo().assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals("future-pack", selected) }
    }

    @Test fun publishedNoctPackIsDownloadedDisplayedAndSelectable() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveOpponentPacks") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val snapshot = runBlocking(Dispatchers.IO) { androidOpponentPackRepository(context).prepareForEntry() }
        val published = checkNotNull(snapshot.pack("noct-moonlibrary")) {
            "The published catalog did not install noct-moonlibrary"
        }
        val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.JAPAN) }
        var selected: String? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalConfiguration provides configuration) {
                OthelloTheme {
                    StandardHomeScreen(
                        opponents = snapshot,
                        onPackSelected = { selected = it },
                        onWinningTips = {},
                    )
                }
            }
        }
        composeRule.onNodeWithText(published.definition.title.resolve("ja"))
            .performScrollTo().assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals("noct-moonlibrary", selected) }
    }
}
