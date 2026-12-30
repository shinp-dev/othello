package com.example.othello.ui

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import com.example.othello.R
import kotlinx.coroutines.CancellationException

internal fun tryOpenLink(url: String, open: (String) -> Unit): Boolean {
    return try {
        open(url)
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: RuntimeException) {
        // Compose reports missing browser handlers as IllegalArgumentException.
        false
    }
}

@Composable
internal fun rememberExternalLink(): (String) -> Unit {
    val handler = LocalUriHandler.current
    var fallback by remember { mutableStateOf<String?>(null) }
    fallback?.let { url ->
        AlertDialog(
            onDismissRequest = { fallback = null },
            title = { Text(appString(R.string.link_unavailable)) },
            text = { SelectionContainer { Text(url) } },
            confirmButton = { Button(onClick = { fallback = null }) { Text(appString(R.string.back)) } },
        )
    }
    return { url -> if (!tryOpenLink(url, handler::openUri)) fallback = url }
}
