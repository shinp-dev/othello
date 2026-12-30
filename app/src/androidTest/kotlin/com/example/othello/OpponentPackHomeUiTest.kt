package com.example.othello

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.designsystem.OthelloTheme
import com.example.othello.opponents.OpponentPhotobook
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import com.example.othello.opponents.catalog.PlayerKey
import com.example.othello.opponents.catalog.androidOpponentPackRepository
import com.example.othello.opponents.catalog.parseOpponentIndex
import com.example.othello.opponents.photobookPages
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class OpponentPackHomeUiTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun eachPlayerGetsAnIndividualPageAndOpensByStableKey() {
        val animals = opponentUiFixture()
        val newPack = animals.copy(definition = animals.definition.copy(id = "future-pack"))
        val unavailable = newPack.copy(definition = newPack.definition.copy(
            id = "expired-pack", availableUntil = Instant.EPOCH,
        ))
        val snapshot = OpponentPackSnapshot(listOf(animals, unavailable, newPack))
        val pages = snapshot.photobookPages()
        assertEquals(16, pages.map { it.key }.distinct().size)
        assertTrue(pages.none { it.key.packId == "expired-pack" })
        val target = PlayerKey("future-pack", "rabbit")
        var selected: PlayerKey? = null
        var tipsOpened = false
        composeRule.setContent {
            OthelloTheme {
                OpponentPhotobook(snapshot, { selected = it }, { tipsOpened = true }, initialPlayer = target)
            }
        }
        composeRule.onNodeWithTag("photobook-open-future-pack.rabbit").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(target, selected) }
        composeRule.onNodeWithTag("photobook-tips").performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue(tipsOpened) }
    }

    @Test fun downloadedOpponentIsDisplayedAndSelectable() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveOpponentPacks") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val snapshot = runBlocking(Dispatchers.IO) { androidOpponentPackRepository(context).prepareForEntry() }
        val baseline = parseOpponentIndex(context.assets.open("opponents/index.json").bufferedReader().use { it.readText() })
        val target = snapshot.photobookPages().first { page -> baseline.none { it.id == page.key.packId } }
        var selected: PlayerKey? = null
        composeRule.setContent {
            OthelloTheme {
                OpponentPhotobook(snapshot, { selected = it }, {}, initialPlayer = target.key)
            }
        }
        composeRule.onNodeWithTag("photobook-open-${target.id}").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(target.key, selected) }
    }
}
