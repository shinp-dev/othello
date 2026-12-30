package com.example.othello.study.about

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.othello.BuildConfig

@Composable
internal fun BuildIdentityText() {
    val build = if (BuildConfig.CHANRIVA_GIT_SHA == "unknown") {
        "unknown"
    } else {
        BuildConfig.CHANRIVA_GIT_SHA + if (BuildConfig.CHANRIVA_GIT_DIRTY) "-dirty" else ""
    }
    Column {
        Text(
            text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = "Build $build",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
