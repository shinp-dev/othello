package com.example.othello.study.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.analysis.api.AnalysisResult
import com.example.othello.analysis.edax.EdaxDataManager
import com.example.othello.analysis.edax.EdaxSettingsStore
import com.example.othello.analysis.edax.ProductionAnalysisEngine
import com.example.othello.board.BoardSteps
import com.example.othello.board.ReviewBoard
import com.example.othello.board.coordinateLabel
import com.example.othello.board.evaluationColor
import com.example.othello.board.formatEvaluation
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.records.LocalGameRecord
import com.example.othello.records.LocalGameRecordStore
import com.example.othello.records.LocalRecordType
import com.example.othello.review.AnalysisRequestGuard
import com.example.othello.review.ReviewInput
import com.example.othello.review.ReviewSession
import com.example.othello.review.VariationSaveTracker
import com.example.othello.ui.PageHeader
import com.example.othello.ui.appString
import com.example.othello.ui.formatLocalDateTime
import com.example.othello.ui.localizeUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun GameReviewScreen(
    input: ReviewInput,
    review: ReviewSession,
    dataManager: EdaxDataManager,
    settingsStore: EdaxSettingsStore,
    engine: ProductionAnalysisEngine,
    localStore: LocalGameRecordStore,
    onBack: () -> Unit,
    onOpenCommonSettings: () -> Unit,
    officialOnly: Boolean = false,
    onSaveMemo: (suspend (String?) -> Unit)? = null,
) {
    val context = LocalContext.current
    val analysisNotStarted = appString(R.string.analysis_not_started)
    val edaxUnavailable = appString(R.string.edax_engine_unavailable)
    val analysisDataNotSet = appString(R.string.analysis_data_not_set)
    val analyzing = appString(R.string.analyzing)
    val analysisCancelled = appString(R.string.analysis_cancelled)
    val guard = remember(input.id) { AnalysisRequestGuard() }
    val scope = rememberCoroutineScope()
    var revision by remember { mutableIntStateOf(0) }
    var analysisRun by remember { mutableIntStateOf(0) }
    var requested by remember(input.id) { mutableStateOf(true) }
    var running by remember { mutableStateOf(false) }
    var result by remember(review.current.stateHash()) { mutableStateOf<AnalysisResult?>(null) }
    var message by remember { mutableStateOf(analysisNotStarted) }
    var variationSaveRevision by remember { mutableIntStateOf(0) }
    var variationSaveInProgress by remember { mutableStateOf(false) }
    var variationSaveError by remember { mutableStateOf<String?>(null) }
    val variationSaveTracker = remember(input.id) { VariationSaveTracker() }
    var showMemoDialog by remember { mutableStateOf(false) }
    var currentMemo by remember(input.id) { mutableStateOf(input.localMemo) }
    val state = remember(revision) { review.current }
    val currentVariationLine = remember(revision) { review.currentVariationLine }
    val isCurrentVariationSaved = remember(revision, variationSaveRevision) {
        variationSaveTracker.isSaved(currentVariationLine)
    }
    val status = remember(revision, analysisRun) { dataManager.commonDataStatus(officialOnly) }
    val reviewSettings = remember(revision, analysisRun) { settingsStore.reviewAnalysisSettings() }
    val settings = remember(revision, analysisRun) { dataManager.analysisSettings(reviewSettings, officialOnly) }
    val navigation = review.navigationState
    val positionKey = state.stateHash()
    val analysisIssue = when {
        !status.nativeAvailable -> edaxUnavailable
        status.evaluationData == null -> analysisDataNotSet
        else -> null
    }

    LaunchedEffect(
        positionKey,
        requested,
        analysisRun,
        analysisIssue,
        reviewSettings.level,
        reviewSettings.timePerCandidateMs,
        status.evaluationData?.sha256,
        status.openingBook?.sha256,
    ) {
        engine.cancel()
        val token = guard.begin(positionKey)
        running = false
        result = null
        if (!requested) return@LaunchedEffect
        if (analysisIssue != null) {
            message = analysisIssue
            return@LaunchedEffect
        }
        if (state.legalMoves.isEmpty()) {
            message = context.getString(R.string.review_no_moves)
            return@LaunchedEffect
        }
        running = true
        message = analyzing
        try {
            val analyzed = review.analyze(engine, settings)
            if (guard.isCurrent(token, review.current.stateHash())) {
                result = analyzed
                message = localizeUserMessage(context, analyzed.message)
                    ?: context.getString(R.string.legal_moves_analyzed, analyzed.evaluations.size)
            }
        } catch (_: CancellationException) {
            if (guard.isCurrent(token, review.current.stateHash())) {
                requested = false
                message = analysisCancelled
            }
        } finally {
            if (guard.isCurrent(token, review.current.stateHash())) running = false
        }
    }
    DisposableEffect(engine) { onDispose { guard.invalidate(); engine.cancel() } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page), verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.compact)) {
        PageHeader(appString(R.string.review_title), onBack)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(input.title, modifier = Modifier.weight(1f))
            if (input.localRecordId != null && onSaveMemo != null) {
                TextButton(onClick = { showMemoDialog = true }) {
                    Text(appString(if (currentMemo.isNullOrBlank()) R.string.add_memo else R.string.edit_memo))
                }
            }
        }
        currentMemo?.takeIf { it.isNotBlank() }?.let { memo ->
            Text(memo.replace("\n", " "), style = MaterialTheme.typography.bodySmall, maxLines = 2)
        }
        input.result?.let { resultValue ->
            Text(
                listOfNotNull(
                    resultValue.userLabel(context),
                    input.finishReason?.userLabel(context),
                    input.finishedAtEpochMillis?.let(::formatLocalDateTime),
                ).joinToString(" / "),
            )
        }
        Text(appString(R.string.ply_variation, review.cursor, review.mainLineLastPly, if (review.isInVariation) appString(R.string.variation_suffix) else ""))
        ReviewBoard(state, review.isInVariation, result?.evaluations.orEmpty().associateBy { it.move }) { position ->
            if (review.playVariation(position)) {
                variationSaveError = null
                revision++
            }
        }
        if (!review.isInVariation) {
            BoardSteps(
                canGoBack = navigation.canGoToPrevious,
                canGoForward = navigation.canGoToNext,
                onPrevious = { review.previous(); revision++ },
                onNext = { review.next(); revision++ },
                onFirst = { review.seek(0); revision++ },
                onLast = { review.seek(review.mainLineLastPly); revision++ },
                firstEnabled = navigation.canGoToFirst,
                lastEnabled = navigation.canGoToLast,
            )
            Button(onClick = {
                variationSaveError = null
                review.beginVariation()
                revision++
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(appString(R.string.start_variation)) }
            if (review.mainLineLastPly > 0) {
                Slider(
                    value = review.cursor.toFloat(),
                    onValueChange = { review.seek(it.toInt()); revision++ },
                    valueRange = 0f..review.mainLineLastPly.toFloat(),
                    steps = review.mainLineLastPly - 1,
                )
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    variationSaveError = null
                    review.cancelVariation()
                    revision++
                }, modifier = Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(6.dp)) { Text(appString(R.string.discard_variation)) }
                Button(onClick = {
                    val completeLine = currentVariationLine ?: return@Button
                    variationSaveError = null
                    variationSaveInProgress = true
                    scope.launch {
                        try {
                            variationSaveTracker.save(completeLine) { savedLine ->
                                localStore.save(LocalGameRecord(java.util.UUID.randomUUID().toString(), savedLine, System.currentTimeMillis(), LocalRecordType.RESEARCH_LINE))
                            }.onSuccess {
                                variationSaveRevision++
                            }.onFailure {
                                variationSaveError = it.message ?: context.getString(R.string.variation_record_save_failed)
                            }
                        } finally {
                            variationSaveInProgress = false
                        }
                    }
                }, enabled = currentVariationLine != null && !isCurrentVariationSaved && !variationSaveInProgress, modifier = Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(6.dp)) {
                    if (isCurrentVariationSaved) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(
                        appString(
                            when {
                                variationSaveInProgress -> R.string.saving_variation
                                isCurrentVariationSaved -> R.string.variation_saved
                                else -> R.string.save_variation_local
                            },
                        ),
                    )
                }
            }
        }
        analysisIssue?.let { issue ->
            Text(issue, color = MaterialTheme.colorScheme.error)
            if (!officialOnly && status.evaluationData == null) {
                OutlinedButton(onClick = onOpenCommonSettings, modifier = Modifier.fillMaxWidth()) {
                    Text(appString(R.string.open_analysis_settings))
                }
            }
        }
        if (analysisIssue == null && state.legalMoves.isNotEmpty()) {
            if (running) {
                OutlinedButton(onClick = {
                    guard.invalidate()
                    requested = false
                    running = false
                    engine.cancel()
                    message = analysisCancelled
                }, modifier = Modifier.fillMaxWidth()) { Text(appString(R.string.cancel_analysis)) }
            } else if (!requested || result?.available == false) {
                OutlinedButton(onClick = {
                    requested = true
                    analysisRun++
                }, modifier = Modifier.fillMaxWidth()) { Text(appString(R.string.analyze_all_legal_moves)) }
            }
        }
        if (analysisIssue == null) Text(message)
        variationSaveError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        result?.evaluations.orEmpty().forEach { evaluation ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(evaluation.move.coordinateLabel(), style = MaterialTheme.typography.bodySmall)
                Text(
                    formatEvaluation(evaluation.score.value),
                    style = MaterialTheme.typography.bodySmall,
                    color = evaluationColor(evaluation.score.value, isBestMove = false),
                )
            }
        }
    }
    if (showMemoDialog && onSaveMemo != null) {
        RecordMemoDialog(
            initial = currentMemo,
            onDismiss = { showMemoDialog = false },
            persist = onSaveMemo,
            onSaved = { currentMemo = it; showMemoDialog = false },
        )
    }
}
