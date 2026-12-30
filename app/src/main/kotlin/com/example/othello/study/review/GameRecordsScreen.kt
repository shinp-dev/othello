package com.example.othello.study.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaDangerButton
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.records.LocalGameRecord
import com.example.othello.records.LocalGameRecordReadResult
import com.example.othello.records.LocalGameRecordStore
import com.example.othello.review.ReviewInput
import com.example.othello.ui.PageHeader
import com.example.othello.ui.appString
import com.example.othello.ui.formatLocalDateTime
import kotlinx.coroutines.launch

@Composable
internal fun GameRecordsScreen(
    localStore: LocalGameRecordStore,
    onBack: () -> Unit,
    onReview: (ReviewInput) -> Unit,
) {
    val context = LocalContext.current
    var records by remember { mutableStateOf<List<LocalGameRecord>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var readWarning by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<LocalGameRecord?>(null) }
    var memoTarget by remember { mutableStateOf<LocalGameRecord?>(null) }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            runCatching { localStore.listResult(50) }
                .onSuccess { result: LocalGameRecordReadResult ->
                    records = result.records
                    readWarning = result.corruptLineCount.takeIf { it > 0 }?.let {
                        if (result.recoveryCompleted) {
                            context.getString(R.string.game_records_warning_quarantine, it)
                        } else {
                            context.getString(R.string.game_records_warning_recovery, it)
                        }
                    }
                    error = null
                }
                .onFailure { error = it.message ?: context.getString(R.string.game_records_load_failed) }
        }
    }

    LaunchedEffect(localStore) { reload() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.compact),
    ) {
        PageHeader(appString(R.string.game_records), onBack)
        Text(appString(R.string.game_records_note), style = MaterialTheme.typography.bodySmall)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        readWarning?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        when {
            records == null -> Text(appString(R.string.loading))
            records.orEmpty().isEmpty() -> Text(appString(R.string.game_records_none))
            else -> records.orEmpty().forEach { record ->
                val peoplePlay = record.peoplePlay
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (peoplePlay == null) {
                            Text("${record.displayLabel(context)} / ${record.result?.userLabel(context) ?: appString(R.string.variation_record)}")
                            Text("${formatLocalDateTime(record.createdAtEpochMillis)} / ${appString(R.string.move_count, record.moves.size)}")
                        } else {
                            Text("${record.displayLabel(context)} / ${peoplePlay.resultLabel(context)}")
                            Text(
                                listOf(
                                    peoplePlay.opponentDisplayName,
                                    context.getString(peoplePlay.playerColorLabelRes()),
                                    context.getString(R.string.legacy_time_minutes, peoplePlay.minutes()),
                                    formatLocalDateTime(peoplePlay.playedAtEpochMillis),
                                    context.getString(R.string.move_count, record.moves.size),
                                ).joinToString(" / "),
                            )
                        }
                        Text(record.canonicalMoves, style = MaterialTheme.typography.bodySmall)
                        record.memo?.takeIf { it.isNotBlank() }?.let { memo ->
                            Text(memo.replace("\n", " "), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onReview(record.toReviewInput(context))
                                },
                            ) { Text(appString(R.string.open_record)) }
                            TextButton(onClick = { memoTarget = record }) {
                                Text(appString(if (record.memo.isNullOrBlank()) R.string.add_memo else R.string.edit_memo))
                            }
                            OutlinedButton(onClick = { deleteTarget = record }) { Text(appString(R.string.delete)) }
                        }
                    }
                }
            }
        }
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(appString(R.string.delete_offline_record_confirm)) },
            text = { Text(appString(R.string.irreversible)) },
            confirmButton = {
                ChanrivaDangerButton(onClick = {
                    deleteTarget = null
                    scope.launch {
                        runCatching { localStore.delete(target.localId) }
                            .onSuccess { reload() }
                            .onFailure { error = it.message ?: context.getString(R.string.game_records_delete_failed) }
                    }
                }) { Text(appString(R.string.delete)) }
            },
            dismissButton = { OutlinedButton(onClick = { deleteTarget = null }) { Text(appString(R.string.cancel)) } },
        )
    }
    memoTarget?.let { target ->
        RecordMemoDialog(
            initial = target.memo,
            onDismiss = { memoTarget = null },
            persist = { draft -> localStore.updateMemo(target.localId, draft) },
            onSaved = { memoTarget = null; reload() },
        )
    }
}
