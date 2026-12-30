package com.example.othello.study.twoplayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.board.MatchBoard
import com.example.othello.board.ScoreHeader
import com.example.othello.board.localMatchStatusText
import com.example.othello.board.rememberMatchState
import com.example.othello.designsystem.ChanrivaDangerButton
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.game.Disc
import com.example.othello.match.LocalMatchController
import com.example.othello.match.LocalMatchMode
import com.example.othello.storage.LocalGameRecordPersistenceCoordinator
import com.example.othello.storage.LocalRecordSaveStatus
import com.example.othello.ui.appString
import com.example.othello.ui.localizeUserMessage

@Composable
internal fun TwoPlayerMatchScreen(
    persistence: LocalGameRecordPersistenceCoordinator,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val controller = remember { LocalMatchController(mode = LocalMatchMode.HUMAN, humanDisc = Disc.BLACK) }
    val viewState = rememberMatchState(controller, persistence)
    var confirmResign by remember { mutableStateOf(false) }
    var confirmRestart by remember { mutableStateOf(false) }
    val saveStates by persistence.saveStates.collectAsState()
    fun undoMove() {
        if (!viewState.canUndo) return
        controller.undo()?.let { result ->
            result.invalidatedRecord?.let { persistence.discard(it.localId) }
            confirmResign = false
        }
    }
    fun resetMatch() {
        confirmRestart = false
        controller.reset()
        confirmResign = false
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text(appString(R.string.back)) }
            Spacer(Modifier.weight(1f))
            Text(appString(R.string.two_player_match), style = MaterialTheme.typography.titleLarge)
        }
        ScoreHeader(viewState.game)
        MatchBoard(viewState, controller)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(localMatchStatusText(viewState.message), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = ::undoMove,
                enabled = viewState.canUndo,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                contentPadding = PaddingValues(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text(appString(R.string.undo_move))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { confirmResign = true },
                enabled = viewState.finishReason == null && !viewState.aiThinking,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text(appString(R.string.resign)) }
            OutlinedButton(
                onClick = {
                    if (viewState.finishReason == null && viewState.game.ply > 0) confirmRestart = true
                    else resetMatch()
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text(appString(R.string.new_match)) }
        }
        localizeUserMessage(context, viewState.error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        viewState.completedRecord?.let { record ->
            when (saveStates[record.localId]?.status) {
                LocalRecordSaveStatus.SAVED -> Text(appString(R.string.local_record_saved))
                LocalRecordSaveStatus.FAILED -> {
                    Text(
                        localizeUserMessage(context, saveStates[record.localId]?.errorMessage) ?: appString(R.string.local_record_save_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedButton(onClick = { persistence.retry(record.localId) }) { Text(appString(R.string.retry_save)) }
                }
                LocalRecordSaveStatus.PENDING,
                LocalRecordSaveStatus.SAVING,
                null -> Text(appString(R.string.local_record_saving))
                LocalRecordSaveStatus.DISCARDING,
                LocalRecordSaveStatus.DISCARDED,
                LocalRecordSaveStatus.DISCARD_FAILED -> Unit
            }
        }
    }
    if (confirmRestart) {
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text(appString(R.string.restart_match_title)) },
            text = { Text(appString(R.string.restart_match_message)) },
            confirmButton = {
                Button(onClick = ::resetMatch) { Text(appString(R.string.new_match)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmRestart = false }) { Text(appString(R.string.cancel)) }
            },
        )
    }
    if (confirmResign) {
        AlertDialog(
            onDismissRequest = { confirmResign = false },
            title = { Text(appString(R.string.resign_confirm_title)) },
            text = { Text(appString(R.string.local_resign_text)) },
            confirmButton = {
                ChanrivaDangerButton(onClick = { confirmResign = false; controller.resign(viewState.game.currentPlayer) }) { Text(appString(R.string.resign_action)) }
            },
            dismissButton = { OutlinedButton(onClick = { confirmResign = false }) { Text(appString(R.string.continue_label)) } },
        )
    }
}
