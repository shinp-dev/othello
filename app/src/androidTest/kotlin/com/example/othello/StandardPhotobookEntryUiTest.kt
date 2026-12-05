package com.example.othello

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import com.example.othello.designsystem.OthelloTheme
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StandardPhotobookEntryUiTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun coldEntryKeepsThePhotobookVisibleUntilTheCoverArrivesAndWarmEntryUsesCache() {
        val allowBootstrap = CompletableDeferred<Unit>()
        val bootstrapCalls = AtomicInteger()
        val bootstrap = StandardBootstrapController(
            prepareContent = {
                if (bootstrapCalls.incrementAndGet() == 1) allowBootstrap.await()
                StandardContentSnapshot(emptyList())
            },
            aiPreparation = StandardAiPreparationController { error("no engine in this UI fixture") },
            prepareOpponents = { OpponentPackSnapshot(listOf(opponentUiFixture("animal"))) },
            dispatcher = Dispatchers.IO,
        )
        val media = DeferredCoverSource()
        composeRule.setContent {
            OthelloTheme {
                AuthenticatedModeRoute(
                    userId = "casual-entry",
                    standardBootstrapOverride = bootstrap,
                    photobookCoverSource = media,
                ) {}
            }
        }

        openCasual()
        composeRule.onNodeWithTag("photobook-home").assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-entry-loading").assertIsDisplayed()
        composeRule.onNodeWithTag("home-chapter-casual").assertDoesNotExist()

        // Bootstrap and CMS are paced separately: neither loading phase renders legacy art.
        allowBootstrap.complete(Unit)
        awaitTag("photobook-loading-animal")
        composeRule.onNodeWithTag("photobook-home").assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-fallback-animal", useUnmergedTree = true).assertDoesNotExist()
        media.allowIndex.complete(Unit)
        composeRule.waitUntil(timeoutMillis = 5_000) { media.coverCalls.get() == 1 }
        composeRule.onNodeWithTag("photobook-loading-animal", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-fallback-animal", useUnmergedTree = true).assertDoesNotExist()
        media.allowCover.complete(Unit)
        awaitTag("photobook-remote-animal")

        Espresso.pressBack()
        composeRule.onNodeWithTag("home-chapter-casual").assertIsDisplayed()
        openCasual()
        // The refresh remains suspended on purpose. Cached artwork must still show immediately.
        composeRule.onNodeWithTag("photobook-remote-animal", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-loading-animal", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("photobook-fallback-animal", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(1, media.coverCalls.get())
    }

    @Test fun failedCoverFallsBackAfterTheRequestNotBefore() {
        val media = DeferredCoverSource(image = null)
        composeRule.setContent {
            OthelloTheme {
                StandardHomeScreen(
                    opponents = OpponentPackSnapshot(listOf(opponentUiFixture("animal"))),
                    onPackSelected = {},
                    onWinningTips = {},
                    coverSource = media,
                )
            }
        }
        awaitTag("photobook-loading-animal")
        media.allowIndex.complete(Unit)
        composeRule.waitUntil(timeoutMillis = 5_000) { media.coverCalls.get() == 1 }
        media.allowCover.complete(Unit)
        awaitTag("photobook-fallback-animal")
    }

    private fun openCasual() = composeRule.onNodeWithTag("home-chapter-casual").performClick()

    private fun awaitTag(tag: String) = composeRule.waitUntil(timeoutMillis = 5_000) {
        composeRule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    private class DeferredCoverSource(
        private val image: Bitmap? = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888),
    ) : PhotobookCoverSource {
        val allowIndex = CompletableDeferred<Unit>()
        val allowCover = CompletableDeferred<Unit>()
        val coverCalls = AtomicInteger()
        private val indexCalls = AtomicInteger()
        private val allowWarmRefresh = CompletableDeferred<Unit>()
        private val catalog = mapOf("animal" to "fixture-animal")
        @Volatile private var savedIndex: Map<String, String>? = null
        @Volatile private var savedCover: Bitmap? = null

        override fun cachedIndex() = savedIndex
        override fun cachedCover(url: String) = savedCover

        override suspend fun index(): Map<String, String> {
            if (indexCalls.incrementAndGet() == 1) allowIndex.await() else allowWarmRefresh.await()
            savedIndex = catalog
            return catalog
        }

        override suspend fun cover(url: String): Bitmap? {
            coverCalls.incrementAndGet()
            allowCover.await()
            savedCover = image
            return image
        }
    }
}
