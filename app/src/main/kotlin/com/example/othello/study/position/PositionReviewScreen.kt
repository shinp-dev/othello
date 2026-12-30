package com.example.othello.study.position

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.analysis.api.AnalysisResult
import com.example.othello.analysis.edax.EdaxDataManager
import com.example.othello.analysis.edax.EdaxSettingsStore
import com.example.othello.analysis.edax.ProductionAnalysisEngine
import com.example.othello.board.BoardSteps
import com.example.othello.board.ReviewBoard
import com.example.othello.designsystem.ChanrivaScreenHeader
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.game.Disc
import com.example.othello.review.PositionReviewAnalysisCompletion
import com.example.othello.review.PositionReviewAnalysisCoordinator
import com.example.othello.review.PositionReviewAnalysisStart
import com.example.othello.review.PositionReviewSession
import com.example.othello.review.PositionReviewStore
import com.example.othello.ui.appString
import com.example.othello.ui.localizeUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun PositionReviewScreen(
    id: String,
    initialTitle: String,
    createdAtEpochMillis: Long,
    session: PositionReviewSession,
    store: PositionReviewStore,
    dataManager: EdaxDataManager,
    settingsStore: EdaxSettingsStore,
    engine: ProductionAnalysisEngine,
    onBack: () -> Unit,
    onOpenCommonSettings: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val analysisCoordinator = remember(id) { PositionReviewAnalysisCoordinator() }
    var title by remember(id) { mutableStateOf(initialTitle) }
    var revision by remember { mutableIntStateOf(0) }
    var retryGeneration by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AnalysisResult?>(null) }
    var message by remember { mutableStateOf(context.getString(R.string.analysis_not_started)) }
    var analysisFailed by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    val state = remember(revision) { session.current }
    val dataStatus = remember(revision, retryGeneration) { dataManager.commonDataStatus() }
    val reviewSettings = remember(revision, retryGeneration) { settingsStore.reviewAnalysisSettings() }
    val settings = remember(revision, retryGeneration) { dataManager.analysisSettings(reviewSettings) }
    val positionKey = state.stateHash()
    val analysisIssue = when {
        !dataStatus.nativeAvailable -> context.getString(R.string.edax_engine_unavailable)
        dataStatus.evaluationData == null -> context.getString(R.string.analysis_data_not_set)
        else -> null
    }

    LaunchedEffect(
        positionKey,
        retryGeneration,
        analysisIssue,
        reviewSettings.level,
        reviewSettings.timePerCandidateMs,
        dataStatus.evaluationData?.sha256,
        dataStatus.openingBook?.sha256,
    ) {
        engine.cancel()
        running = false
        result = null
        analysisFailed = false
        val start = analysisCoordinator.begin(state, settings)
        if (start == PositionReviewAnalysisStart.NoLegalMoves) {
            message = context.getString(R.string.legal_moves_analyzed, 0)
            return@LaunchedEffect
        }
        if (analysisIssue != null) {
            message = analysisIssue
            return@LaunchedEffect
        }

        when (start) {
            is PositionReviewAnalysisStart.Cached -> {
                result = start.result
                message = localizeUserMessage(context, start.result.message)
                    ?: context.getString(R.string.legal_moves_analyzed, start.result.evaluations.size)
            }
            is PositionReviewAnalysisStart.Analyze -> {
                val request = start.request
                running = true
                message = context.getString(R.string.analyzing)
                try {
                    val analyzed = request.execute(engine)
                    val currentSettings = dataManager.analysisSettings(settingsStore.reviewAnalysisSettings())
                    when (analysisCoordinator.complete(request, session.current, currentSettings, analyzed)) {
                        PositionReviewAnalysisCompletion.ACCEPTED -> {
                            result = analyzed
                            message = localizeUserMessage(context, analyzed.message)
                                ?: context.getString(R.string.legal_moves_analyzed, analyzed.evaluations.size)
                        }
                        PositionReviewAnalysisCompletion.FAILED -> {
                            analysisFailed = true
                            message = localizeUserMessage(context, analyzed.message)
                                ?: context.getString(R.string.unknown_reason)
                        }
                        PositionReviewAnalysisCompletion.STALE -> Unit
                    }
                } catch (_: CancellationException) {
                } catch (failure: Throwable) {
                    val currentSettings = dataManager.analysisSettings(settingsStore.reviewAnalysisSettings())
                    if (analysisCoordinator.isCurrent(request, session.current, currentSettings)) {
                        analysisFailed = true
                        message = localizeUserMessage(context, failure.message)
                            ?: context.getString(R.string.unknown_reason)
                    }
                } finally {
                    val currentSettings = dataManager.analysisSettings(settingsStore.reviewAnalysisSettings())
                    if (analysisCoordinator.isCurrent(request, session.current, currentSettings)) running = false
                }
            }
            PositionReviewAnalysisStart.NoLegalMoves -> Unit
        }
    }
    DisposableEffect(engine, analysisCoordinator) {
        onDispose {
            analysisCoordinator.clear()
            engine.cancel()
        }
    }

    fun invalidateAnalysis() {
        analysisCoordinator.invalidate()
        engine.cancel()
        running = false
        result = null
        analysisFailed = false
        message = context.getString(R.string.analysis_not_started)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.compact),
    ) {
        ChanrivaScreenHeader(appString(R.string.position_review), onBack, backLabel = appString(R.string.back))
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(80) },
            label = { Text(appString(R.string.position_review_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "${appString(R.string.position_review_progress, session.cursor, session.lastIndex)} / " +
                appString(if (state.currentPlayer == Disc.BLACK) R.string.black_to_move else R.string.white_to_move),
        )
        ReviewBoard(state, true, result?.evaluations.orEmpty().associateBy { it.move }) { position ->
            if (session.play(position)) {
                invalidateAnalysis()
                revision++
            }
        }
        BoardSteps(
            canGoBack = session.canUndo,
            canGoForward = session.canRedo,
            onPrevious = { session.previous(); invalidateAnalysis(); revision++ },
            onNext = { session.next(); invalidateAnalysis(); revision++ },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { session.reset(); invalidateAnalysis(); revision++ },
                enabled = session.canUndo,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                contentPadding = PaddingValues(6.dp),
            ) { Text(appString(R.string.return_to_initial_position)) }
            Button(
                onClick = {
                    val normalizedTitle = title.trim().ifEmpty { context.getString(R.string.position_review) }
                    scope.launch {
                        runCatching {
                            store.save(
                                session.toRecord(
                                    id = id,
                                    title = normalizedTitle,
                                    createdAtEpochMillis = createdAtEpochMillis,
                                    updatedAtEpochMillis = System.currentTimeMillis(),
                                ),
                            )
                        }.onSuccess {
                            title = normalizedTitle
                            onSaved(normalizedTitle)
                            saveMessage = context.getString(R.string.position_review_saved)
                        }.onFailure {
                            saveMessage = context.getString(R.string.position_review_save_failed)
                        }
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                contentPadding = PaddingValues(6.dp),
            ) { Text(appString(R.string.save_position_review)) }
        }
        saveMessage?.let { Text(it) }
        analysisIssue?.let { issue ->
            Text(issue, color = MaterialTheme.colorScheme.error)
            if (dataStatus.evaluationData == null) {
                OutlinedButton(onClick = onOpenCommonSettings, modifier = Modifier.fillMaxWidth()) {
                    Text(appString(R.string.open_analysis_settings))
                }
            }
        }
        if (analysisIssue == null) Text(message)
        if (analysisFailed && analysisIssue == null && state.legalMoves.isNotEmpty()) {
            OutlinedButton(
                onClick = { invalidateAnalysis(); retryGeneration++ },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(appString(R.string.retry)) }
        }
    }
}
