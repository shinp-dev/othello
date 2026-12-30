package com.example.othello

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.othello.designsystem.OthelloTheme
import com.example.othello.opponents.OpponentAchievement
import com.example.othello.opponents.match.OpponentMatchOutcome
import com.example.othello.opponents.match.OpponentMatchResult
import com.example.othello.opponents.match.OpponentResultDialog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OpponentResultDialogUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val pack = opponentUiFixture()

    @Test
    fun resultShowsOpponentArtworkAndCanOpenReview() {
        var reviewCount = 0
        composeRule.setContent {
            OthelloTheme {
                OpponentResultDialog(
                    installedPack = pack,
                    player = pack.definition.players.last(),
                    presentation = OpponentMatchResult(
                        outcome = OpponentMatchOutcome.WIN,
                        achievement = OpponentAchievement.PACK_COMPLETE,
                    ),
                    onRetry = {},
                    onChooseOpponent = {},
                    onReview = { reviewCount++ },
                )
            }
        }

        composeRule.onNodeWithTag("casual-ai-result-dialog").assertExists()
        composeRule.onNodeWithTag("casual-ai-result-image").assertExists()
        composeRule.onNodeWithTag("opponent-review").performClick()
        composeRule.runOnIdle { org.junit.Assert.assertEquals(1, reviewCount) }
    }
}
