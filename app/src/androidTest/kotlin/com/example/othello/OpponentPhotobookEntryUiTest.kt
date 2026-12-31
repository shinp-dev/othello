package com.example.othello

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.analysis.api.OfficialEvaluationAsset
import com.example.othello.board.ActiveMatches
import com.example.othello.designsystem.OthelloTheme
import com.example.othello.opponents.OpponentPhotobook
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import com.example.othello.opponents.catalog.PlayerKey
import com.example.othello.opponents.match.OpponentMatchRoute
import org.junit.Rule
import org.junit.Test

class OpponentPhotobookEntryUiTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun directEntryUsesSelectedPlayerEvenWithFormerPrerequisitesAndNewPackId() {
        val original = opponentUiFixture()
        val pack = original.copy(definition = original.definition.copy(id = "new-catalog"))
        val opponents = OpponentPackSnapshot(listOf(pack))
        val player = pack.definition.players.last()
        val key = PlayerKey(pack.definition.id, player.id)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val language = context.resources.configuration.locales[0].language
        composeRule.setContent {
            OthelloTheme {
                var selected by remember { mutableStateOf<PlayerKey?>(null) }
                if (selected == null) {
                    OpponentPhotobook(opponents, { selected = it }, {}, initialPlayer = key)
                } else {
                    OpponentMatchRoute(
                        opponents, selected,
                        OfficialEvaluationAsset("fixture", "a".repeat(64)),
                        matches = remember { ActiveMatches() },
                        onUpdate = {},
                        onBack = { selected = null },
                    )
                }
            }
        }
        composeRule.onNodeWithTag("photobook-open-new-catalog.${player.id}").performScrollTo().performClick()
        composeRule.onNodeWithTag("casual-ai-board").assertIsDisplayed()
        composeRule.onNodeWithText(player.name.resolve(language)).assertIsDisplayed()
        composeRule.onNodeWithTag("casual-opponent-companion").assertIsDisplayed()
        composeRule.onNodeWithTag("photobook-pager").assertDoesNotExist()
    }

    @Test fun removedSelectionNeverLaunchesAReplacementPlayer() {
        val pack = opponentUiFixture()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.setContent {
            OthelloTheme {
                OpponentMatchRoute(
                    OpponentPackSnapshot(listOf(pack)),
                    PlayerKey(pack.definition.id, "removed"),
                    null,
                    matches = remember { ActiveMatches() },
                    onUpdate = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText(context.getString(R.string.opponent_pack_unavailable)).assertIsDisplayed()
        composeRule.onNodeWithTag("casual-ai-board").assertDoesNotExist()
    }
}
