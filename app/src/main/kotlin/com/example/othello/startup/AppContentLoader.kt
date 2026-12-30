package com.example.othello.startup

import com.example.othello.analysis.api.OfficialEvaluationAsset
import com.example.othello.events.RealEventUiState
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One snapshot per process. Entering a feature never starts a download. */
internal data class AppContent(
    val opponents: OpponentPackSnapshot?,
    val evaluation: OfficialEvaluationAsset?,
    val events: RealEventUiState,
) {
    val needsOpponents get() = opponents == null || opponents.diagnostics.isNotEmpty()
    val needsEvents get() = events !is RealEventUiState.Loaded || events.needsUpdate
    val needsUpdate get() = needsOpponents || needsEvents || evaluation == null
}

internal class AppContentLoader(
    private val loadOpponents: suspend () -> OpponentPackSnapshot,
    private val loadEvaluation: suspend () -> OfficialEvaluationAsset,
    private val loadEvents: suspend () -> RealEventUiState,
    private val report: (String, Exception) -> Unit,
) {
    private val lock = Mutex()
    private var current: AppContent? = null

    // Retain working data on partial failures. Rotation and re-entry share the same result.
    suspend fun prepare(retryFailed: Boolean = false): AppContent = lock.withLock {
        val previous = current
        if (previous != null && (!retryFailed || !previous.needsUpdate)) return@withLock previous
        withContext(Dispatchers.IO) {
            val opponents = async {
                if (previous != null && !previous.needsOpponents) previous.opponents
                else attempt("OpponentCatalog", loadOpponents) ?: previous?.opponents
            }
            val evaluation = async {
                previous?.evaluation ?: attempt("OfficialEvaluation", loadEvaluation)
            }
            val events = async {
                if (previous != null && !previous.needsEvents) previous.events
                else attempt("ChanrivaEvents", loadEvents) ?: previous?.events ?: RealEventUiState.Failed
            }
            AppContent(opponents.await(), evaluation.await(), events.await())
        }.also { current = it }
    }

    private suspend fun <T> attempt(tag: String, load: suspend () -> T): T? = try {
        load()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        report(tag, failure)
        null
    }
}
