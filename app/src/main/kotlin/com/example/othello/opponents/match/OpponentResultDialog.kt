package com.example.othello.opponents.match

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.othello.R
import com.example.othello.opponents.OpponentAchievement
import com.example.othello.opponents.catalog.InstalledOpponentPack
import com.example.othello.opponents.catalog.Player
import com.example.othello.opponents.opponentText
import com.example.othello.ui.appString

internal enum class OpponentResultAction { RETRY, CHOOSE_OPPONENT, REMATCH }

internal data class OpponentResultActions(
    val primary: OpponentResultAction,
    val secondary: OpponentResultAction,
)

internal fun opponentResultActions(presentation: OpponentMatchResult): OpponentResultActions = when {
    presentation.outcome != OpponentMatchOutcome.WIN -> OpponentResultActions(
        primary = OpponentResultAction.RETRY,
        secondary = OpponentResultAction.CHOOSE_OPPONENT,
    )
    else -> OpponentResultActions(
        primary = OpponentResultAction.CHOOSE_OPPONENT,
        secondary = OpponentResultAction.REMATCH,
    )
}

@Composable
internal fun OpponentResultDialog(
    installedPack: InstalledOpponentPack,
    player: Player,
    presentation: OpponentMatchResult,
    onRetry: () -> Unit,
    onChooseOpponent: () -> Unit,
    onReview: () -> Unit,
    saveFailed: Boolean = false,
    onRetrySave: () -> Unit = {},
) {
    val actions = opponentResultActions(presentation)
    val title = when {
        presentation.winHighlight == OpponentWinHighlight.COMEBACK -> appString(R.string.opponent_ai_comeback_title)
        presentation.winHighlight == OpponentWinHighlight.CLUTCH -> appString(R.string.opponent_ai_clutch_title)
        presentation.outcome == OpponentMatchOutcome.WIN -> appString(R.string.opponent_ai_result_win)
        presentation.outcome == OpponentMatchOutcome.LOSS -> appString(R.string.opponent_ai_opponent_wins)
        else -> appString(R.string.opponent_ai_result_draw)
    }

    AlertDialog(
        modifier = Modifier.testTag("casual-ai-result-dialog"),
        onDismissRequest = onChooseOpponent,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedOpponentImage(
                    image = if (presentation.outcome == OpponentMatchOutcome.WIN) {
                        installedPack.image(player.loseImage)
                    } else {
                        installedPack.image(player.winImage)
                    },
                    name = opponentText(player.name),
                    tag = "casual-ai-result-image",
                )

                when (presentation.winHighlight) {
                    OpponentWinHighlight.COMEBACK -> Text(
                        text = appString(R.string.opponent_ai_comeback_message),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OpponentWinHighlight.CLUTCH -> Text(
                        text = appString(R.string.opponent_ai_clutch_message),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OpponentWinHighlight.NONE -> Unit
                }

                if (presentation.achievement != OpponentAchievement.NONE) {
                    Text(
                        text = appString(R.string.opponent_first_clear, opponentText(player.name)),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (presentation.achievement == OpponentAchievement.PACK_COMPLETE) {
                    Text(
                        text = appString(R.string.opponent_ai_conquered),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (saveFailed) {
                    Text(
                        text = appString(R.string.local_record_save_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedButton(onClick = onRetrySave) {
                        Text(appString(R.string.retry_save))
                    }
                }
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = { runOpponentResultAction(actions.primary, onRetry, onChooseOpponent) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(opponentResultActionLabel(actions.primary)) }
                OutlinedButton(
                    onClick = onReview,
                    modifier = Modifier.fillMaxWidth().testTag("opponent-review"),
                ) { Text(appString(R.string.opponent_review)) }
                OutlinedButton(
                    onClick = { runOpponentResultAction(actions.secondary, onRetry, onChooseOpponent) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(opponentResultActionLabel(actions.secondary)) }
            }
        },
    )
}

private fun runOpponentResultAction(
    action: OpponentResultAction,
    onRetry: () -> Unit,
    onChooseOpponent: () -> Unit,
) {
    when (action) {
        OpponentResultAction.RETRY,
        OpponentResultAction.REMATCH,
        -> onRetry()
        OpponentResultAction.CHOOSE_OPPONENT,
        -> onChooseOpponent()
    }
}

@Composable
private fun opponentResultActionLabel(action: OpponentResultAction): String = when (action) {
    OpponentResultAction.RETRY -> appString(R.string.opponent_ai_result_retry)
    OpponentResultAction.REMATCH -> appString(R.string.opponent_ai_result_rematch)
    OpponentResultAction.CHOOSE_OPPONENT -> appString(R.string.opponent_ai_result_choose_opponent)
}

@Composable
private fun AnimatedOpponentImage(
    image: java.io.File,
    name: String,
    tag: String,
) {
    var visible by remember(image) { mutableStateOf(false) }
    LaunchedEffect(image) { visible = true }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.72f,
        animationSpec = tween(durationMillis = 360),
        label = "opponent-scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "opponent-alpha",
    )
    AsyncImage(
        model = image,
        contentDescription = name,
        modifier = Modifier
            .size(220.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .testTag(tag),
    )
}
