package com.example.othello.study.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.analysis.edax.EdaxDataManager
import com.example.othello.analysis.edax.ImportedAnalysisFile
import com.example.othello.designsystem.ChanrivaNavigationRow
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.ui.PageHeader
import com.example.othello.ui.appString
import com.example.othello.ui.formatLocalDateTime
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
private fun EvaluationChoice(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected, onClick = null, enabled = enabled)
        Text(label)
    }
}

@Composable
internal fun CommonSettingsScreen(
    manager: EdaxDataManager,
    onDataChanged: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember(manager) { mutableStateOf(manager.commonDataStatus()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(false) }
    var deleteEvaluationConfirmation by remember { mutableStateOf(false) }
    var deleteBookConfirmation by remember { mutableStateOf(false) }
    fun refresh() { status = manager.commonDataStatus(); onDataChanged() }
    fun importEvaluation(uri: android.net.Uri) {
        busy = true
        scope.launch {
            runCatching { manager.importEvaluationData(uri) }
                .onSuccess { message = context.getString(R.string.eval_imported); messageIsError = false; refresh() }
                .onFailure {
                    message = context.getString(R.string.eval_import_failed)
                    messageIsError = true
                }
            busy = false
        }
    }
    fun selectEvaluation(sha256: String?) {
        messageIsError = !manager.selectEvaluationData(sha256)
        message = if (messageIsError) context.getString(R.string.eval_import_failed) else null
        refresh()
    }
    fun importBook(uri: android.net.Uri) {
        busy = true
        scope.launch {
            runCatching { manager.importOpeningBook(uri) }
                .onSuccess { message = context.getString(R.string.book_imported); messageIsError = false; refresh() }
                .onFailure {
                    message = context.getString(R.string.book_import_failed)
                    messageIsError = true
                }
            busy = false
        }
    }

    val evaluationPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::importEvaluation)
    }
    val bookPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::importBook)
    }

    BackHandler(enabled = busy) { }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.section),
    ) {
        PageHeader(appString(R.string.common_settings), onBack, enabled = !busy)
        AnalysisFileStatus(appString(R.string.analysis_data), status.evaluationData, required = true)
        Text(appString(R.string.eval_scope), style = MaterialTheme.typography.bodySmall)
        Column(Modifier.selectableGroup()) {
            if (status.officialEvaluation != null) {
                EvaluationChoice(appString(R.string.standard_evaluation), status.reviewOverride == null, !busy) {
                    selectEvaluation(null)
                }
            } else {
                Text(appString(R.string.eval_missing), color = MaterialTheme.colorScheme.error)
            }
            status.importedEvaluations.forEach { file ->
                val duplicate = status.importedEvaluations.count { it.fileName == file.fileName } > 1
                val label = if (duplicate) "${file.fileName} (${file.sha256.take(8)})" else file.fileName
                EvaluationChoice(label, status.reviewOverride?.sha256 == file.sha256, !busy) {
                    selectEvaluation(file.sha256)
                }
            }
        }
        ChanrivaNavigationRow(
            title = appString(R.string.choose_eval),
            onClick = if (status.nativeAvailable && !busy) {
                { evaluationPicker.launch(arrayOf("application/octet-stream", "*/*")) }
            } else null,
        )
        if (status.reviewOverride != null) {
            ChanrivaNavigationRow(
                title = appString(R.string.delete_eval),
                onClick = if (!busy) ({ deleteEvaluationConfirmation = true }) else null,
            )
        }

        AnalysisFileStatus(appString(R.string.opening_book), status.openingBook, required = false)
        ChanrivaNavigationRow(
            title = appString(R.string.choose_book),
            onClick = if (status.nativeAvailable && !busy) {
                { bookPicker.launch(arrayOf("application/octet-stream", "*/*")) }
            } else null,
        )
        if (status.openingBook != null) {
            ChanrivaNavigationRow(
                title = appString(R.string.delete_book),
                onClick = if (!busy) ({ deleteBookConfirmation = true }) else null,
            )
        }

        if (busy) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(appString(R.string.processing_copy))
            Text(appString(R.string.wait_processing), style = MaterialTheme.typography.bodySmall)
        }
        message?.let { Text(it, color = if (messageIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) }
    }
    if (deleteEvaluationConfirmation) {
        AlertDialog(
            onDismissRequest = { deleteEvaluationConfirmation = false },
            title = { Text(appString(R.string.delete_eval_confirm_title)) },
            text = {
                Text(appString(if (status.officialEvaluation != null) R.string.delete_eval_use_shared else R.string.delete_eval_confirm_text))
            },
            confirmButton = {
                Button(onClick = {
                    deleteEvaluationConfirmation = false
                    manager.deleteEvaluationData()
                    message = context.getString(R.string.eval_deleted)
                    messageIsError = false
                    refresh()
                }) { Text(appString(R.string.delete)) }
            },
            dismissButton = { OutlinedButton(onClick = { deleteEvaluationConfirmation = false }) { Text(appString(R.string.cancel)) } },
        )
    }
    if (deleteBookConfirmation) {
        AlertDialog(
            onDismissRequest = { deleteBookConfirmation = false },
            title = { Text(appString(R.string.delete_book_confirm_title)) },
            text = { Text(appString(R.string.delete_book_confirm_text)) },
            confirmButton = {
                Button(onClick = {
                    deleteBookConfirmation = false
                    manager.deleteOpeningBook()
                    message = context.getString(R.string.book_deleted)
                    messageIsError = false
                    refresh()
                }) { Text(appString(R.string.delete)) }
            },
            dismissButton = { OutlinedButton(onClick = { deleteBookConfirmation = false }) { Text(appString(R.string.cancel)) } },
        )
    }
}

@Composable
private fun AnalysisFileStatus(label: String, file: ImportedAnalysisFile?, required: Boolean) {
    var showDetails by remember(file?.sha256) { mutableStateOf(false) }
    Text(appString(R.string.file_status, label, appString(if (file == null) R.string.not_configured else R.string.configured)), style = MaterialTheme.typography.titleSmall)
    if (file == null) {
        Text(appString(if (required) R.string.analysis_required else R.string.optional_search), style = MaterialTheme.typography.bodySmall)
    } else {
        Text(appString(R.string.imported_at, formatLocalDateTime(file.importedAtEpochMillis)), style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { showDetails = !showDetails }) {
            Text(appString(if (showDetails) R.string.close_details else R.string.details))
        }
        if (showDetails) {
            Text(appString(R.string.file_name, file.fileName), style = MaterialTheme.typography.bodySmall)
            val context = LocalContext.current
            val size = formatAnalysisFileSize(file.sizeBytes) { context.getString(R.string.file_size_under_kib, it) }
            Text(appString(R.string.file_size, size), style = MaterialTheme.typography.bodySmall)
            Text("SHA-256: ${file.sha256}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

internal fun formatAnalysisFileSize(sizeBytes: Long, underKib: (Long) -> String): String = when {
    sizeBytes < 1024L -> underKib(sizeBytes)
    sizeBytes < 1024L * 1024L -> String.format(Locale.ROOT, "%.1f KiB", sizeBytes / 1024.0)
    else -> String.format(Locale.ROOT, "%.1f MiB", sizeBytes / (1024.0 * 1024.0))
}
