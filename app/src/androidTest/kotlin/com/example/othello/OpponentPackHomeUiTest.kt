package com.example.othello

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.designsystem.OthelloTheme
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
                    loadRemoteCovers = false,
                )
            }
        }
        composeRule.onNodeWithText(context.getString(R.string.standard_home_animals_title)).assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-open-animal").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals("animal", selected) }
        composeRule.onNodeWithTag("photobook-next").performScrollTo().performClick()
        composeRule.onNodeWithText(context.getString(R.string.standard_home_king_title)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-cover-lione-boss").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals("lione-boss", selected) }
        composeRule.onNodeWithText(context.getString(R.string.standard_winning_tips_title)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(true, tipsOpened) }
    }

    @Test fun additionalCatalogPackIsDiscoveredAndSelectable() {
        val animals = opponentUiFixture("animal")
        val noct = animals.copy(definition = animals.definition.copy(
            id = "noct-moonlibrary",
            title = OpponentText(mapOf("en" to "The Moonlit Library", "ja" to "The Moonlit Library")),
            home = OpponentHomePlacement(OpponentHomeSection.CHALLENGES, OpponentHomeStyle.COMPACT, 19),
        ))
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
                    opponents = OpponentPackSnapshot(listOf(unavailable, newPack, noct, animals)),
                    onPackSelected = { selected = it },
                    onWinningTips = {},
                    loadRemoteCovers = false,
                )
            }
        }
        composeRule.onNodeWithText("Expired catalog pack").assertDoesNotExist()
        composeRule.onNodeWithTag("photobook-cover-animal").performTouchInput { swipeLeft() }
        composeRule.onNodeWithText("The Moonlit Library").assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-fallback-noct-moonlibrary", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-cover-noct-moonlibrary").performClick()
        composeRule.runOnIdle { assertEquals("noct-moonlibrary", selected) }
        composeRule.onNodeWithTag("photobook-next").performScrollTo().performClick()
        composeRule.onNodeWithText("Additional catalog pack").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-open-future-pack").performScrollTo().performClick()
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
                        initialPackId = published.definition.id,
                        onPackSelected = { selected = it },
                        onWinningTips = {},
                    )
                }
            }
        }
        val remoteCover = composeRule.onNodeWithTag("photobook-remote-noct-moonlibrary", useUnmergedTree = true)
        composeRule.waitUntil(timeoutMillis = 22_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("photobook-remote-noct-moonlibrary"),
                useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        remoteCover.assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-cover-noct-moonlibrary").performClick()
        composeRule.runOnIdle { assertEquals("noct-moonlibrary", selected) }
    }
    @Test fun sidecarAcceptsOnlyExactVersionedStaticUrls() {
        val allowed = "https://raw.githubusercontent.com/shinp-dev/chanriva-content/main/opponents/photobook/covers/noct-v1.webp"
        assertTrue(OpponentPhotobookMedia.acceptsCover(allowed))
        listOf(
            allowed.replace("https://", "http://"),
            allowed.replace("raw.githubusercontent.com", "raw.githubusercontent.com.example.org"),
            allowed.replace("/covers/", "/covers/%2e%2e/"),
            allowed.replace("/covers/", "/covers/../covers/"),
            allowed.replace("/main/", "/other/"),
            allowed.replace(".webp", ".png"),
            allowed + "?redirect=true",
        ).forEach { assertFalse(OpponentPhotobookMedia.acceptsCover(it)) }
        val json = """{"schemaVersion":1,"covers":{"noct-moonlibrary":"$allowed","bad":"https://other.example/"}}"""
        assertEquals(mapOf("noct-moonlibrary" to allowed), OpponentPhotobookMedia.parseIndex(json))
        assertTrue(OpponentPhotobookMedia.parseIndex(json.replace(":1,", ":2,")).isEmpty())
        assertTrue(OpponentPhotobookMedia.parseIndex("not JSON").isEmpty())
    }
}
