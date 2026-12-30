package com.example.othello.study.position

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaDangerButton
import com.example.othello.designsystem.ChanrivaNavigationRow
import com.example.othello.designsystem.ChanrivaScreenHeader
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.game.Disc
import com.example.othello.review.PositionReviewRecord
import com.example.othello.review.PositionReviewStore
import com.example.othello.ui.appString
import kotlinx.coroutines.launch

@Composable
internal fun PositionReviewHomeScreen(
    store: PositionReviewStore,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onOpen: (PositionReviewRecord) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var records by remember { mutableStateOf<List<PositionReviewRecord>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var deleteTarget by remember { mutableStateOf<PositionReviewRecord?>(null) }

    LaunchedEffect(reload) {
        error = null
        runCatching { store.list() }
            .onSuccess { records = it }
            .onFailure { error = context.getString(R.string.position_review_list_load_failed) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.section),
    ) {
        ChanrivaScreenHeader(appString(R.string.position_review), onBack, backLabel = appString(R.string.back))
        ChanrivaNavigationRow(
            title = appString(R.string.new_position_review),
            supportingText = appString(R.string.position_review_supporting),
            onClick = onNew,
            emphasized = true,
        )
        Text(appString(R.string.saved_position_reviews), style = MaterialTheme.typography.titleMedium)
        when {
            error != null -> Text(requireNotNull(error), color = MaterialTheme.colorScheme.error)
            records == null -> Text(appString(R.string.loading))
            records!!.isEmpty() -> Text(appString(R.string.no_saved_position_reviews))
            else -> records!!.forEach { record ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(record.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOf(
                                appString(R.string.black_count, record.initialBoard.count(Disc.BLACK)),
                                appString(R.string.white_count, record.initialBoard.count(Disc.WHITE)),
                                appString(if (record.initialSideToMove == Disc.BLACK) R.string.black_to_move else R.string.white_to_move),
                            ).joinToString(" / "),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onOpen(record) }, modifier = Modifier.weight(1f)) {
                                Text(appString(R.string.open_position_review))
                            }
                            OutlinedButton(onClick = { deleteTarget = record }, modifier = Modifier.weight(1f)) {
                                Text(appString(R.string.delete))
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(appString(R.string.delete_position_review_title)) },
            text = { Text(target.title) },
            confirmButton = {
                ChanrivaDangerButton(onClick = {
                    deleteTarget = null
                    scope.launch {
                        runCatching { store.delete(target.id) }
                            .onSuccess { reload++ }
                            .onFailure { error = context.getString(R.string.position_review_delete_failed) }
                    }
                }) { Text(appString(R.string.delete)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { deleteTarget = null }) { Text(appString(R.string.cancel)) }
            },
        )
    }
}
