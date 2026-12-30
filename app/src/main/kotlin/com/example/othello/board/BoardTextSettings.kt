package com.example.othello.board

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaColors
import com.example.othello.ui.appString
import kotlin.math.min

internal enum class BoardTextSize(
    val storedValue: String,
    val targetSp: Float,
) {
    STANDARD("standard", 10f),
    LARGE("large", 12f),
    EXTRA_LARGE("extra_large", 16f),
    ;

    companion object {
        fun fromStoredValue(value: String?): BoardTextSize =
            values().firstOrNull { it.storedValue == value } ?: LARGE
    }
}

internal class BoardTextSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var textSize: BoardTextSize
        get() = BoardTextSize.fromStoredValue(preferences.getString(KEY_TEXT_SIZE, null))
        set(value) = preferences.edit().putString(KEY_TEXT_SIZE, value.storedValue).apply()

    private companion object {
        const val FILE_NAME = "chanriva_display_settings"
        const val KEY_TEXT_SIZE = "theory_board_text_size"
    }
}

@Composable
internal fun BoardTextSizeSetting() {
    val context = LocalContext.current
    val store = remember(context) { BoardTextSettingsStore(context) }
    var selected by remember(store) { mutableStateOf(store.textSize) }

    fun select(value: BoardTextSize) {
        selected = value
        store.textSize = value
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(appString(R.string.theory_board_text_size), style = MaterialTheme.typography.titleMedium)
        Text(
            appString(R.string.theory_board_text_size_description),
            style = MaterialTheme.typography.bodySmall,
        )
        BoardTextSize.values().forEach { option ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { select(option) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected == option,
                    onClick = { select(option) },
                )
                Text(
                    appString(
                        when (option) {
                            BoardTextSize.STANDARD -> R.string.theory_board_text_size_standard
                            BoardTextSize.LARGE -> R.string.theory_board_text_size_large
                            BoardTextSize.EXTRA_LARGE -> R.string.theory_board_text_size_extra_large
                        },
                    ),
                )
            }
        }
    }
}

@Composable
internal fun TheoryBoardCandidateLabels(
    edaxText: String,
    metricText: String,
    score: Int?,
    isBestMove: Boolean,
    textSize: BoardTextSize,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fontSizeSp = resolveBoardTextSizeSp(
            textSize = textSize,
            cellHeightDp = maxHeight.value,
            fontScale = LocalDensity.current.fontScale,
            lineCount = 2,
        )
        val textStyle = MaterialTheme.typography.labelSmall.copy(
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * BOARD_LINE_HEIGHT_FACTOR).sp,
        )

        Column(
            Modifier.fillMaxSize().padding(horizontal = 1.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = edaxText,
                modifier = Modifier.fillMaxWidth(),
                color = evaluationColor(score, isBestMove),
                style = textStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = metricText,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = textStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

internal fun evaluationColor(score: Int?, isBestMove: Boolean) = when {
    score != null && score < 0 -> ChanrivaColors.negativeEvaluation
    isBestMove -> ChanrivaColors.studyBlue
    else -> ChanrivaColors.textPrimary
}

internal const val BOARD_LINE_HEIGHT_FACTOR = 1.1f
private const val BOARD_VERTICAL_SAFETY_DP = 4f

internal fun resolveBoardTextSizeSp(
    textSize: BoardTextSize,
    cellHeightDp: Float,
    fontScale: Float,
    lineCount: Int = 2,
): Float {
    val safeFontScale = fontScale.coerceAtLeast(0.1f)
    val safeLineCount = lineCount.coerceAtLeast(1)
    val availableHeightDp = (cellHeightDp - BOARD_VERTICAL_SAFETY_DP).coerceAtLeast(1f)
    val maxByHeightSp = availableHeightDp /
        (safeLineCount * BOARD_LINE_HEIGHT_FACTOR * safeFontScale)
    return min(textSize.targetSp, maxByHeightSp).coerceAtLeast(1f)
}
