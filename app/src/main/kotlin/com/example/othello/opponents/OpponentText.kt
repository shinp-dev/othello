package com.example.othello.opponents

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.example.othello.opponents.catalog.OpponentText

@Composable
internal fun opponentText(text: OpponentText): String = text.resolve(LocalConfiguration.current.locales[0].language)
