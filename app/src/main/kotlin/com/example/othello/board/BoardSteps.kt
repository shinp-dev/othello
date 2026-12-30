package com.example.othello.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.ui.appString

/** Move controls stay directly below the board. Only a recorded game has both endpoints. */
@Composable
internal fun BoardSteps(
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFirst: (() -> Unit)? = null,
    onLast: (() -> Unit)? = null,
    firstEnabled: Boolean = canGoBack,
    lastEnabled: Boolean = canGoForward,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onFirst != null) {
            OutlinedButton(
                onClick = onFirst,
                enabled = firstEnabled,
                modifier = Modifier.weight(0.68f).heightIn(min = 48.dp),
                contentPadding = PaddingValues(4.dp),
            ) { Text(appString(R.string.first)) }
        }
        StepButton(appString(R.string.previous), true, canGoBack, onPrevious, Modifier.weight(1f))
        StepButton(appString(R.string.next), false, canGoForward, onNext, Modifier.weight(1f))
        if (onLast != null) {
            OutlinedButton(
                onClick = onLast,
                enabled = lastEnabled,
                modifier = Modifier.weight(0.68f).heightIn(min = 48.dp),
                contentPadding = PaddingValues(4.dp),
            ) { Text(appString(R.string.last)) }
        }
    }
}

@Composable
private fun StepButton(
    label: String,
    back: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        if (back) Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, Modifier.size(20.dp))
        Text(label)
        if (!back) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp))
    }
}
