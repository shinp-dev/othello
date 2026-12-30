package com.example.othello.opponents.match

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.othello.OthelloApplication
import com.example.othello.R
import com.example.othello.analysis.api.OfficialEvaluationAsset
import com.example.othello.analysis.api.OpponentAiEngine
import com.example.othello.analysis.edax.ProductionOpponentCandidateProvider
import com.example.othello.board.ScoreHeader
import com.example.othello.board.localMatchStatusText
import com.example.othello.board.rememberMatchState
import com.example.othello.designsystem.ChanrivaDangerButton
import com.example.othello.designsystem.ChanrivaScreenHeader
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.game.Disc
import com.example.othello.game.GameStatus
import com.example.othello.match.LocalMatchController
import com.example.othello.match.LocalMatchMode
import com.example.othello.opponents.OpponentPhotobookAtmosphere
import com.example.othello.opponents.OpponentProgressStore
import com.example.othello.opponents.PhotobookPage
import com.example.othello.opponents.catalog.InstalledOpponentPack
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import com.example.othello.opponents.catalog.Player
import com.example.othello.opponents.catalog.PlayerKey
import com.example.othello.opponents.opponentText
import com.example.othello.records.LocalGameRecord
import com.example.othello.records.MatchResult
import com.example.othello.storage.LocalGameRecordPersistenceCoordinator
import com.example.othello.storage.LocalRecordSaveStatus
import com.example.othello.study.StudyRoute
import com.example.othello.ui.appString
import com.example.othello.ui.localizeUserMessage

@Composable
internal fun OpponentMatchRoute(
    opponents: OpponentPackSnapshot,
    selectedPlayer: PlayerKey?,
    evaluation: OfficialEvaluationAsset?,
    onUpdate: () -> Unit,
    onBack: () -> Unit,
) {
    val installed = selectedPlayer?.let { opponents.pack(it.packId) }
        ?.takeIf { it.definition.isVisible(java.time.Instant.now()) }
    val player = selectedPlayer?.let { installed?.definition?.player(it.playerId) }
    if (installed == null || player == null) {
        OpponentMatchSurface {
            ChanrivaScreenHeader(title = appString(R.string.opponent_ai_match), onBack = onBack, backLabel = appString(R.string.back))
            Text(appString(R.string.opponent_pack_unavailable))
        }
        return
    }

    if (evaluation == null) {
        OpponentMatchSurface {
            ChanrivaScreenHeader(title = appString(R.string.opponent_ai_match), onBack = onBack, backLabel = appString(R.string.back))
            Text(appString(R.string.content_update_needed))
            Button(onClick = onUpdate) { Text(appString(R.string.content_update)) }
        }
        return
    }
    val application = LocalContext.current.applicationContext as OthelloApplication
    androidx.compose.runtime.key(selectedPlayer) {
        OpponentMatchScreen(
            installedPack = installed,
            player = player,
            evaluationData = evaluation,
            persistence = application.localGameRecordPersistence.coordinator,
            progressStore = remember(application) { OpponentProgressStore(application) },
            onBack = onBack,
        )
    }
}

@Composable
private fun OpponentMatchScreen(
    installedPack: InstalledOpponentPack,
    player: Player,
    evaluationData: OfficialEvaluationAsset,
    persistence: LocalGameRecordPersistenceCoordinator,
    progressStore: OpponentProgressStore,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val pack = installedPack.definition
    val playerKey = PlayerKey(pack.id, player.id)
    val opponentName = opponentText(player.name)
    val controller = remember(player) {
        LocalMatchController(LocalMatchMode.AI, Disc.BLACK, aiOpponentName = opponentName)
    }
    val engine = remember(player) { OpponentAiEngine(ProductionOpponentCandidateProvider()) }
    val presentationEngine = rememberOpponentPresentationEngine(playerKey)
    val presentationState by presentationEngine.state.collectAsState()
    val highlightTracker = remember(player) { OpponentMatchHighlightTracker() }
    val coordinator = remember(controller, engine, player, evaluationData, presentationEngine, highlightTracker) {
        OpponentMatchCoordinator(
            match = controller,
            engine = engine,
            config = player.ai,
            evaluationData = evaluationData,
            onDecisionReady = { tension, opponentBestScore ->
                highlightTracker.recordDecision(tension, opponentBestScore)
                presentationEngine.accept(OpponentPresentationEvent.DecisionReady(tension))
            },
        )
    }
    val viewState = rememberMatchState(controller, persistence)
    var observedMoveCount by remember(controller) { mutableStateOf(viewState.moves.size) }
    var matchGeneration by remember { mutableStateOf(0) }
    var confirmResign by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var handledRecordId by remember { mutableStateOf<String?>(null) }
    var matchResult by remember(player) { mutableStateOf<OpponentMatchResult?>(null) }
    val saveStates by persistence.saveStates.collectAsState()

    DisposableEffect(coordinator, presentationEngine) {
        onDispose {
            coordinator.cancel()
            presentationEngine.accept(OpponentPresentationEvent.Reset)
        }
    }
    LaunchedEffect(playerKey) {
        presentationEngine.accept(OpponentPresentationEvent.OpponentAppeared)
    }
    LaunchedEffect(viewState.moves.size) {
        val currentMoveCount = viewState.moves.size
        if (currentMoveCount > observedMoveCount) {
            repeat(currentMoveCount - observedMoveCount) {
                presentationEngine.accept(OpponentPresentationEvent.MovePlaced)
            }
        }
        observedMoveCount = currentMoveCount
    }
    LaunchedEffect(controller, matchGeneration, viewState.game, viewState.completedRecord) {
        if (viewState.aiDisc == viewState.game.currentPlayer && !viewState.aiThinking &&
            viewState.completedRecord == null && viewState.game.status is GameStatus.InProgress
        ) {
            coordinator.play()
        }
    }
    LaunchedEffect(viewState.completedRecord?.localId) {
        val record = viewState.completedRecord ?: return@LaunchedEffect
        if (handledRecordId == record.localId) return@LaunchedEffect
        handledRecordId = record.localId

        val outcome = record.humanOutcome()
        val won = outcome == OpponentMatchOutcome.WIN
        val result = OpponentMatchResult(
            outcome = outcome,
            achievement = progressStore.recordResult(pack, player, won, viewState.undoUsed),
            winHighlight = highlightTracker.classify(humanWon = won, undoUsed = viewState.undoUsed),
        )
        matchResult = result
        presentationEngine.accept(result)
    }

    fun undoMove() {
        if (!viewState.canUndo || viewState.completedRecord != null) return
        coordinator.cancel()
        controller.undo()?.let { result ->
            result.invalidatedRecord?.let { persistence.discard(it.localId) }
            confirmResign = false
        }
    }
    fun resetMatch() {
        coordinator.cancel()
        presentationEngine.accept(OpponentPresentationEvent.Reset)
        highlightTracker.reset()
        controller.reset()
        handledRecordId = null
        matchResult = null
        matchGeneration++
        confirmResign = false
    }
    fun requestExit() {
        if (viewState.completedRecord == null) {
            confirmExit = true
        } else {
            onBack()
        }
    }

    // Keep this match and its persistence observer alive while reviewing the finished game.
    val completed = viewState.completedRecord
    var reviewing by remember(completed?.localId) { mutableStateOf(false) }
    var latestMemo by remember(completed?.localId) { mutableStateOf(completed?.memo) }
    if (reviewing && completed != null) {
        StudyRoute(
            initialReview = remember(completed, latestMemo) { completed.copy(memo = latestMemo) },
            onExit = { memo ->
                latestMemo = memo
                reviewing = false
            },
        )
        return
    }
    BackHandler(onBack = ::requestExit)

    OpponentMatchSurface(scene = PhotobookPage(installedPack, player)) {
        ChanrivaScreenHeader(
            title = opponentName,
            onBack = ::requestExit,
            backLabel = appString(R.string.back),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(Modifier.weight(1f)) { ScoreHeader(viewState.game) }
            OpponentCompanion(
                pack = installedPack, player = player,
                active = !confirmExit && !confirmResign && viewState.completedRecord == null,
            )
        }
        Box(Modifier.fillMaxWidth().testTag("casual-ai-board")) {
            OpponentBoardEffectHost(presentationState) {
                OpponentPassAwareBoard(viewState, controller)
            }
        }
        Text(
            localMatchStatusText(viewState.message),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        if (viewState.aiThinking) {
            Text(appString(R.string.ai_thinking), modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        localizeUserMessage(context, viewState.error)?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        if (viewState.completedRecord == null) {
            OutlinedButton(
                onClick = ::undoMove,
                enabled = viewState.canUndo,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(appString(R.string.undo_move)) }
            OutlinedButton(
                onClick = { confirmResign = true },
                enabled = !viewState.aiThinking,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(appString(R.string.resign)) }
        }
    }
    matchResult?.let { presentation ->
        OpponentResultDialog(
            installedPack = installedPack,
            player = player,
            presentation = presentation,
            onRetry = ::resetMatch,
            onReview = { reviewing = true },
            onChooseOpponent = onBack,
            saveFailed = viewState.completedRecord?.let { record ->
                saveStates[record.localId]?.status == LocalRecordSaveStatus.FAILED
            } == true,
            onRetrySave = {
                viewState.completedRecord?.let { persistence.retry(it.localId) }
            },
        )
    }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(appString(R.string.opponent_ai_exit_title)) },
            text = { Text(appString(R.string.opponent_ai_exit_message)) },
            confirmButton = {
                ChanrivaDangerButton(
                    onClick = {
                        confirmExit = false
                        coordinator.cancel()
                        onBack()
                    },
                ) { Text(appString(R.string.opponent_ai_exit_action)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmExit = false }) {
                    Text(appString(R.string.continue_label))
                }
            },
        )
    }
    if (confirmResign) {
        AlertDialog(
            onDismissRequest = { confirmResign = false },
            title = { Text(appString(R.string.resign_confirm_title)) },
            text = { Text(appString(R.string.local_resign_text)) },
            confirmButton = {
                ChanrivaDangerButton(
                    onClick = { confirmResign = false; controller.resign(Disc.BLACK) },
                ) { Text(appString(R.string.resign_action)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmResign = false }) {
                    Text(appString(R.string.continue_label))
                }
            },
        )
    }
}

private fun LocalGameRecord.humanOutcome(): OpponentMatchOutcome {
    val completedResult = requireNotNull(result) { "completed Opponent AI record requires a result" }
    val humanDisc = requireNotNull(playerDisc) { "completed Opponent AI record requires playerDisc" }
    return when (completedResult) {
        MatchResult.DRAW -> OpponentMatchOutcome.DRAW
        MatchResult.BLACK_WIN -> if (humanDisc == Disc.BLACK) OpponentMatchOutcome.WIN else OpponentMatchOutcome.LOSS
        MatchResult.WHITE_WIN -> if (humanDisc == Disc.WHITE) OpponentMatchOutcome.WIN else OpponentMatchOutcome.LOSS
    }
}

@Composable
private fun OpponentMatchSurface(
    scene: PhotobookPage? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = if (scene == null) MaterialTheme.colorScheme.surface else Color(0xFF111616),
        contentColor = if (scene == null) MaterialTheme.colorScheme.onSurface else Color(0xFFF1E9D6),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (scene != null) OpponentPhotobookAtmosphere(scene, foregroundAlpha = 0.91f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(ChanrivaSpacing.page),
                verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.section),
                content = content,
            )
        }
    }
}
