package com.example.othello.study.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.othello.R
import com.example.othello.analysis.edax.EdaxSettingsStore
import com.example.othello.analysis.edax.ReviewAnalysisSettings
import com.example.othello.board.BoardTextSizeSetting
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.ui.PageHeader
import com.example.othello.ui.appString
import kotlin.math.roundToInt

@Composable
internal fun ReviewSettingsScreen(
    settingsStore: EdaxSettingsStore,
    onBack: () -> Unit,
) {
    var settings by remember(settingsStore) { mutableStateOf(settingsStore.reviewAnalysisSettings()) }
    var showHighLoadWarning by remember { mutableStateOf(false) }
    val maximumLevel = ReviewAnalysisSettings.maximumLevel(settings.highLoadAnalysisEnabled)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.section),
    ) {
        PageHeader(appString(R.string.review_settings), onBack)
        SettingSwitchRow(
            title = appString(R.string.high_load_analysis),
            checked = settings.highLoadAnalysisEnabled,
            onCheckedChange = { enabled ->
                if (enabled) {
                    showHighLoadWarning = true
                } else {
                    settingsStore.setHighLoadAnalysisEnabled(false)
                    settings = settingsStore.reviewAnalysisSettings()
                }
            },
        )
        if (settings.highLoadAnalysisEnabled) {
            Text(appString(R.string.high_load_warning), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }
        Text(appString(R.string.analysis_level, settings.level))
        Slider(
            value = settings.level.toFloat(),
            onValueChange = {
                settings = settings.copy(
                    level = it.roundToInt().coerceIn(
                        ReviewAnalysisSettings.MIN_LEVEL,
                        maximumLevel,
                    ),
                )
            },
            onValueChangeFinished = { settingsStore.setReviewAnalysisLevel(settings.level) },
            valueRange = ReviewAnalysisSettings.MIN_LEVEL.toFloat()..maximumLevel.toFloat(),
            steps = maximumLevel - ReviewAnalysisSettings.MIN_LEVEL - 1,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(appString(R.string.analysis_time, settings.timePerCandidateMs))
        Slider(
            value = settings.timePerCandidateMs.toFloat(),
            onValueChange = { settings = settings.copy(timePerCandidateMs = snapAnalysisTime(it)) },
            onValueChangeFinished = {
                settingsStore.setReviewAnalysisTimePerCandidateMs(settings.timePerCandidateMs)
            },
            valueRange = EdaxSettingsStore.MIN_ANALYSIS_TIME_MS.toFloat()..EdaxSettingsStore.MAX_ANALYSIS_TIME_MS.toFloat(),
            steps = analysisTimeSliderSteps,
            modifier = Modifier.fillMaxWidth(),
        )
        BoardTextSizeSetting()
    }

    if (showHighLoadWarning) {
        AlertDialog(
            onDismissRequest = { showHighLoadWarning = false },
            title = { Text(appString(R.string.high_load_analysis_confirm)) },
            text = { Text(appString(R.string.high_load_warning)) },
            confirmButton = {
                Button(onClick = {
                    settingsStore.setHighLoadAnalysisEnabled(true)
                    settings = settingsStore.reviewAnalysisSettings()
                    showHighLoadWarning = false
                }) { Text(appString(R.string.enable)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showHighLoadWarning = false }) { Text(appString(R.string.cancel)) }
            },
        )
    }
}

private val analysisTimeSliderSteps =
    (EdaxSettingsStore.MAX_ANALYSIS_TIME_MS - EdaxSettingsStore.MIN_ANALYSIS_TIME_MS) /
        EdaxSettingsStore.ANALYSIS_TIME_STEP_MS - 1

private fun snapAnalysisTime(value: Float): Int {
    val offsetSteps = ((value - EdaxSettingsStore.MIN_ANALYSIS_TIME_MS) /
        EdaxSettingsStore.ANALYSIS_TIME_STEP_MS).roundToInt()
    return (EdaxSettingsStore.MIN_ANALYSIS_TIME_MS + offsetSteps * EdaxSettingsStore.ANALYSIS_TIME_STEP_MS)
        .coerceIn(EdaxSettingsStore.MIN_ANALYSIS_TIME_MS, EdaxSettingsStore.MAX_ANALYSIS_TIME_MS)
}
