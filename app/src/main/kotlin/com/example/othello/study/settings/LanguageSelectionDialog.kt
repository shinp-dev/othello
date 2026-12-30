package com.example.othello.study.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.example.othello.R
import com.example.othello.ui.appString

@Composable
internal fun LanguageSelectionDialog(
    selectedLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.language_dialog_title)) },
        text = {
            Column {
                listOf(
                    AppLanguage.SYSTEM_DEFAULT to appString(R.string.language_system_default),
                    AppLanguage.JAPANESE to appString(R.string.language_japanese),
                    AppLanguage.ENGLISH to appString(R.string.language_english),
                ).forEach { (language, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = language == selectedLanguage, onClick = { onSelect(language) })
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {},
    )
}
