package com.example.othello

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.othello.designsystem.OthelloTheme

/** Separate, login-free build for testing the same Standard opponent UI and engine. */
class OpponentPackPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OthelloTheme {
                var pack by rememberSaveable { mutableStateOf<String?>(null) }
                var tips by rememberSaveable { mutableStateOf(false) }
                StandardBootstrapRoute(userId = PreviewUserId, onBack = { finish() }) { _, opponents, aiState, retry ->
                    BackHandler(enabled = pack != null || tips) { pack = null; tips = false }
                    when {
                        tips -> StandardWinningTipsRoute(onBack = { tips = false })
                        pack != null -> StandardAiPackRoute(
                            opponents = opponents,
                            selectedPackId = pack,
                            userId = PreviewUserId,
                            preparationState = aiState,
                            onRetryPreparation = retry,
                            onBack = { pack = null },
                        )
                        else -> StandardHomeScreen(
                            opponents = opponents,
                            onPackSelected = { pack = it },
                            onWinningTips = { tips = true },
                        )
                    }
                }
            }
        }
    }

    private companion object {
        const val PreviewUserId = "opponent-pack-preview"
    }
}
