package com.example.othello.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.othello.match.LocalMatchController
import com.example.othello.match.LocalMatchViewState
import com.example.othello.storage.LocalGameRecordPersistenceCoordinator

@Composable
internal fun rememberMatchState(
    controller: LocalMatchController,
    persistence: LocalGameRecordPersistenceCoordinator,
): LocalMatchViewState {
    var viewState by remember(controller) { mutableStateOf(controller.viewState) }
    DisposableEffect(controller, persistence) {
        val closeable = controller.observe { next ->
            viewState = next
            next.completedRecord?.let(persistence::enqueue)
        }
        onDispose { closeable.close() }
    }
    return viewState
}
