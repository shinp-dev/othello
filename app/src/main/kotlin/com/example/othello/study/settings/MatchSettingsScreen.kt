package com.example.othello.study.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.ui.PageHeader
import com.example.othello.ui.appString

@Composable
internal fun MatchSettingsScreen(
    onBack: () -> Unit,
    audioSettings: AudioSettingsStore,
) {
    var enabled by remember { mutableStateOf(audioSettings.opponentSounds) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.section),
    ) {
        PageHeader(appString(R.string.match_settings), onBack)
        SettingSwitchRow(
            title = appString(R.string.match_audio),
            checked = enabled,
            onCheckedChange = {
                audioSettings.opponentSounds = it
                enabled = it
            },
        )
    }
}
