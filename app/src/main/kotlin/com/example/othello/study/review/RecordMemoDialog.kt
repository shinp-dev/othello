package com.example.othello.study.review

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.othello.R
import com.example.othello.ui.appString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun RecordMemoDialog(
    initial: String?,
    onDismiss: () -> Unit,
    persist: suspend (String?) -> Unit,
    onSaved: (String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(initial.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(appString(if (initial.isNullOrBlank()) R.string.add_memo else R.string.edit_memo)) },
        text = {
            Column {
                TextField(
                    value = draft,
                    onValueChange = { draft = it; failed = false },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(appString(R.string.memo_about_record)) },
                    minLines = 3,
                    maxLines = 8,
                )
                if (failed) Text(appString(R.string.memo_save_failed), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(enabled = !saving, onClick = {
                saving = true
                scope.launch {
                    val memo = draft.trim().takeIf { it.isNotEmpty() }
                    try {
                        persist(memo)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        failed = true
                        return@launch
                    } finally {
                        saving = false
                    }
                    onSaved(memo)
                }
            }) { Text(appString(R.string.save)) }
        },
        dismissButton = { OutlinedButton(enabled = !saving, onClick = onDismiss) { Text(appString(R.string.cancel)) } },
    )
}
