package com.example.othello.ui

import androidx.compose.runtime.Composable
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaScreenHeader

@Composable
internal fun PageHeader(title: String, onBack: () -> Unit, enabled: Boolean = true) {
    ChanrivaScreenHeader(title, onBack, enabled, backLabel = appString(R.string.back))
}
