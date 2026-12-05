package com.example.othello

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.othello.auth.UserSession
import com.example.othello.analysis.edax.EdaxDataManager
import com.example.othello.analysis.edax.EdaxSettingsStore
import com.example.othello.analysis.edax.ProductionAiMoveEngine
import com.example.othello.analysis.edax.ProductionAnalysisEngine
import com.example.othello.designsystem.OthelloTheme
import com.example.othello.designsystem.ChanrivaColors
import com.example.othello.designsystem.ChanrivaDangerButton
import com.example.othello.designsystem.ChanrivaNavigationRow
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.game.Disc
import com.example.othello.game.Position
import com.example.othello.match.LocalMatchController
import com.example.othello.match.LocalMatchMode
import com.example.othello.match.LocalMatchViewState
import com.example.othello.review.ReviewInput
import com.example.othello.review.ReviewSession
import com.example.othello.review.PositionReviewRecord
import com.example.othello.review.PositionReviewSession
import java.util.UUID
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OthelloTheme {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                            .background(MaterialTheme.colorScheme.background),
                    )
                    OthelloApp()
                }
            }
        }
    }
}

private data class PositionReviewWorkspace(
    val id: String,
    val title: String,
    val createdAtEpochMillis: Long,
    val session: PositionReviewSession,
)

@Composable
private fun OthelloApp(
    versionGateOwner: VersionGateViewModel = viewModel(),
) {
    VersionGate(versionGateOwner) {
        AuthenticatedRoot(
        )
    }
}

@Composable
private fun AuthenticatedRoot(
    sessionOwner: OnlineSessionViewModel = viewModel(),
) {
    AuthGate(sessionOwner) { session ->
        val application = LocalContext.current.applicationContext as OthelloApplication
        val playProfileRepository = sessionOwner.component?.playProfileRepository
        val playProfileFlow = remember(playProfileRepository, application) {
            playProfileRepository?.let {
                PlayProfileSelectionFlow(it, application.pendingPlayProfileStore)
            }
        }
        AuthenticatedModeRoute(
            userId = session.userId,
            playProfileFlow = playProfileFlow,
            peoplePlaySession = sessionOwner.peoplePlaySession,
            peopleSocialAvailability = sessionOwner.peopleSocialAvailability,
        ) { onSwitchMode ->
            AuthenticatedApp(
                sessionOwner = sessionOwner,
                session = session,
                onSwitchMode = onSwitchMode,
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    sessionOwner: OnlineSessionViewModel,
    session: UserSession,
    onSwitchMode: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val application = context.applicationContext as OthelloApplication
    val audioSettings = remember { AudioSettingsStore(context) }
    val analysisDataManager = remember { EdaxDataManager(context) }
    val edaxSettings = remember { EdaxSettingsStore(context) }
    val analysisEngine = remember { ProductionAnalysisEngine() }
    val aiMoveEngine = remember { ProductionAiMoveEngine() }
    val localRecordStore = application.localGameRecordStore
    val positionReviewStore = application.positionReviewStore
    val theorySessionStore = application.theorySessionStore
    val theorySessionPersistence = application.theorySessionPersistence.coordinator
    val theoryAnalysisCache = application.theoryAnalysisCache
    val localRecordPersistence = application.localGameRecordPersistence.coordinator
    val localRecordSaveStates by localRecordPersistence.saveStates.collectAsState()
    var localMatch by remember { mutableStateOf(false) }
    var localMatchMode by remember { mutableStateOf(LocalMatchMode.HUMAN) }
    var localHumanDisc by remember { mutableStateOf(Disc.BLACK) }
    var destination by remember { mutableStateOf(AppDestination.PLAY) }
    var selectedReviewInput by remember { mutableStateOf<ReviewInput?>(null) }
    val selectedReviewSession = remember(selectedReviewInput?.id) {
        selectedReviewInput?.let(::ReviewSession)
    }
    var positionReviewWorkspace by remember { mutableStateOf<PositionReviewWorkspace?>(null) }
    var commonSettingsBackDestination by remember { mutableStateOf(AppDestination.PLAY) }
    var reviewBackDestination by remember { mutableStateOf(AppDestination.PLAY) }
    val scope = rememberCoroutineScope()
    val component = requireNotNull(sessionOwner.component) { "Authenticated app requires Supabase component" }
    var logoutError by remember { mutableStateOf<String?>(null) }
    var logoutInProgress by remember { mutableStateOf(false) }
    val parentDestination = backDestination(
        destination,
        reviewBackDestination,
        commonSettingsBackDestination,
    )
    BackHandler(enabled = localMatch || parentDestination != null) {
        when {
            localMatch -> { localMatch = false; destination = AppDestination.PLAY }
            parentDestination != null -> destination = parentDestination
        }
    }
    Surface(Modifier.fillMaxSize().statusBarsPadding()) {
        Box(Modifier.fillMaxSize()) {
            val failedLocalRecordSaves = localRecordSaveStates.values.filter {
                it.status == LocalRecordSaveStatus.FAILED ||
                    it.status == LocalRecordSaveStatus.DISCARD_FAILED
            }
            when {
                localMatch -> LocalMatchScreen(
                    mode = localMatchMode,
                    humanDisc = localHumanDisc,
                    dataManager = analysisDataManager,
                    settingsStore = edaxSettings,
                    engine = aiMoveEngine,
                    persistence = localRecordPersistence,
                    onBack = { localMatch = false; destination = AppDestination.PLAY },
                )
                destination == AppDestination.PLAY -> DeepEnjoyScreen(
                    failedLocalRecordSaveCount = failedLocalRecordSaves.size,
                    onRetryFailedLocalRecords = {
                        failedLocalRecordSaves.forEach { failed ->
                            localRecordPersistence.retry(failed.localId)
                        }
                    },
                    onLocalAiStart = { destination = AppDestination.LOCAL_AI_SETUP },
                    onLocalHumanStart = {
                        localMatchMode = LocalMatchMode.HUMAN
                        localHumanDisc = Disc.BLACK
                        localMatch = true
                    },
                    onPositionReview = { destination = AppDestination.POSITION_REVIEW_HOME },
                    onTheoryExploration = { destination = AppDestination.THEORY_EXPLORATION },
                    onOfflineRecords = { destination = AppDestination.OFFLINE_RECORDS },
                    onMatchSettings = { destination = AppDestination.MATCH_SETTINGS },
                    onReviewSettings = { destination = AppDestination.REVIEW_SETTINGS },
                    onCommonSettings = {
                        commonSettingsBackDestination = AppDestination.PLAY
                        destination = AppDestination.COMMON_SETTINGS
                    },
                    onMore = { destination = AppDestination.MORE },
                )
                destination == AppDestination.THEORY_EXPLORATION -> TheoryExplorationScreen(
                    sessionStore = theorySessionStore,
                    persistence = theorySessionPersistence,
                    analysisCache = theoryAnalysisCache,
                    dataManager = analysisDataManager,
                    settingsStore = edaxSettings,
                    engine = analysisEngine,
                    onBack = { destination = AppDestination.PLAY },
                    onOpenCommonSettings = {
                        commonSettingsBackDestination = AppDestination.THEORY_EXPLORATION
                        destination = AppDestination.COMMON_SETTINGS
                    },
                )
                destination == AppDestination.POSITION_REVIEW_HOME -> PositionReviewHomeScreen(
                    store = positionReviewStore,
                    onBack = { destination = AppDestination.PLAY },
                    onNew = {
                        positionReviewWorkspace = null
                        destination = AppDestination.POSITION_REVIEW_INPUT
                    },
                    onOpen = { record: PositionReviewRecord ->
                        positionReviewWorkspace = PositionReviewWorkspace(
                            id = record.id,
                            title = record.title,
                            createdAtEpochMillis = record.createdAtEpochMillis,
                            session = PositionReviewSession(record),
                        )
                        destination = AppDestination.POSITION_REVIEW
                    },
                )
                destination == AppDestination.POSITION_REVIEW_INPUT -> PositionReviewInputScreen(
                    onBack = { destination = AppDestination.POSITION_REVIEW_HOME },
                    onStart = { board, side, title ->
                        val now = System.currentTimeMillis()
                        positionReviewWorkspace = PositionReviewWorkspace(
                            id = UUID.randomUUID().toString(),
                            title = title,
                            createdAtEpochMillis = now,
                            session = PositionReviewSession(board, side),
                        )
                        destination = AppDestination.POSITION_REVIEW
                    },
                )
                destination == AppDestination.POSITION_REVIEW && positionReviewWorkspace != null -> {
                    val workspace = requireNotNull(positionReviewWorkspace)
                    PositionReviewScreen(
                        id = workspace.id,
                        initialTitle = workspace.title,
                        createdAtEpochMillis = workspace.createdAtEpochMillis,
                        session = workspace.session,
                        store = positionReviewStore,
                        dataManager = analysisDataManager,
                        settingsStore = edaxSettings,
                        engine = analysisEngine,
                        onBack = { destination = AppDestination.POSITION_REVIEW_HOME },
                        onOpenCommonSettings = {
                            commonSettingsBackDestination = AppDestination.POSITION_REVIEW
                            destination = AppDestination.COMMON_SETTINGS
                        },
                        onSaved = { savedTitle ->
                            positionReviewWorkspace = workspace.copy(title = savedTitle)
                        },
                    )
                }
                destination == AppDestination.OFFLINE_RECORDS -> OfflineRecordsScreen(
                    localStore = localRecordStore,
                    onBack = { destination = AppDestination.PLAY },
                    onReview = {
                        selectedReviewInput = it
                        reviewBackDestination = AppDestination.OFFLINE_RECORDS
                        destination = AppDestination.REVIEW
                    },
                )
                destination == AppDestination.REVIEW && selectedReviewInput != null && selectedReviewSession != null -> ReviewScreenV2(
                    input = requireNotNull(selectedReviewInput),
                    review = selectedReviewSession,
                    dataManager = analysisDataManager,
                    settingsStore = edaxSettings,
                    engine = analysisEngine,
                    localStore = localRecordStore,
                    onBack = { destination = reviewBackDestination },
                    onOpenCommonSettings = {
                        commonSettingsBackDestination = AppDestination.REVIEW
                        destination = AppDestination.COMMON_SETTINGS
                    },
                    onSaveMemo = { memo ->
                        selectedReviewInput?.localRecordId?.let { localId ->
                            scope.launch {
                                runCatching { localRecordStore.updateMemo(localId, memo) }
                                    .onFailure { /* The review screen remains usable; list reload reports store errors. */ }
                            }
                        }
                    },
                )
                destination == AppDestination.ACCOUNT -> AccountScreen(
                    userId = session.userId,
                    playProfileRepository = component.playProfileRepository,
                    logoutInProgress = logoutInProgress,
                    logoutError = logoutError,
                    onBack = { destination = AppDestination.MORE },
                    onAccountDeletion = { destination = AppDestination.ACCOUNT_DELETION },
                    onLogout = {
                        scope.launch {
                            logoutInProgress = true
                            logoutError = null
                            sessionOwner.signOut()
                                .onFailure { logoutError = authErrorMessage(AuthOperation.SIGN_OUT, it) }
                            logoutInProgress = false
                        }
                    },
                )
                destination == AppDestination.ACCOUNT_DELETION -> AccountDeletionScreen(
                    component.accountDeletionRepository,
                    onBack = { destination = AppDestination.ACCOUNT },
                    onRequested = {
                        scope.launch {
                            sessionOwner.finishAccountDeletionSession()
                        }
                    },
                )
                destination == AppDestination.MATCH_SETTINGS -> MatchSettingsScreen(
                    onBack = { destination = AppDestination.PLAY },
                    onAiSettings = { destination = AppDestination.AI_MATCH_SETTINGS },
                    onCommonMatchSettings = { destination = AppDestination.MATCH_COMMON_SETTINGS },
                )
                destination == AppDestination.AI_MATCH_SETTINGS -> AiMatchSettingsScreen(
                    onBack = { destination = AppDestination.MATCH_SETTINGS },
                    edaxSettings = edaxSettings,
                )
                destination == AppDestination.MATCH_COMMON_SETTINGS -> MatchCommonSettingsScreen(
                    onBack = { destination = AppDestination.MATCH_SETTINGS },
                    audioSettings = audioSettings,
                )
                destination == AppDestination.REVIEW_SETTINGS -> ReviewSettingsScreen(
                    settingsStore = edaxSettings,
                    onBack = { destination = AppDestination.PLAY },
                )
                destination == AppDestination.COMMON_SETTINGS -> CommonSettingsScreen(
                    manager = analysisDataManager,
                    onDataChanged = {
                        analysisEngine.clearCache()
                        scope.launch { theoryAnalysisCache.clear() }
                    },
                    onBack = { destination = commonSettingsBackDestination },
                )
                destination == AppDestination.LOCAL_AI_SETUP -> LocalAiSetupScreen(
                    dataManager = analysisDataManager,
                    settingsStore = edaxSettings,
                    selectedDisc = localHumanDisc,
                    onDiscSelected = { localHumanDisc = it },
                    onBack = { destination = AppDestination.PLAY },
                    onOpenCommonSettings = {
                        commonSettingsBackDestination = AppDestination.LOCAL_AI_SETUP
                        destination = AppDestination.COMMON_SETTINGS
                    },
                    onStart = {
                        localMatchMode = LocalMatchMode.AI
                        localMatch = true
                        destination = AppDestination.PLAY
                    },
                )
                destination == AppDestination.MORE -> MoreScreen(
                    onBack = { destination = AppDestination.PLAY },
                    onAccount = { destination = AppDestination.ACCOUNT },
                    onAbout = { destination = AppDestination.ABOUT },
                )
                destination == AppDestination.ABOUT -> AboutScreen(
                    onBack = { destination = AppDestination.MORE },
                    onPrivacy = { uriHandler.openUri("https://chanriva.shinp-studio.com/privacy") },
                    onLicenses = { destination = AppDestination.OSS_LICENSES },
                )
                destination == AppDestination.OSS_LICENSES -> OpenSourceLicensesScreen(
                    onBack = { destination = AppDestination.ABOUT },
                    onEdax = { destination = AppDestination.EDAX_LICENSE },
                    onOtherOss = { destination = AppDestination.OTHER_OSS_LICENSES },
                )
                destination == AppDestination.EDAX_LICENSE -> EdaxLicenseScreen(
                    onBack = { destination = AppDestination.OSS_LICENSES },
                )
                destination == AppDestination.OTHER_OSS_LICENSES -> OtherOssLicensesScreen(
                    onBack = { destination = AppDestination.OSS_LICENSES },
                )
                else -> Unit
            }
        }
    }
}

@Composable
private fun LocalMatchScreen(
    mode: LocalMatchMode,
    humanDisc: Disc,
    dataManager: EdaxDataManager,
    settingsStore: EdaxSettingsStore,
    engine: ProductionAiMoveEngine,
    persistence: LocalGameRecordPersistenceCoordinator,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val controller = remember(mode, humanDisc) { LocalMatchController(mode = mode, humanDisc = humanDisc) }
    val aiTurnController = remember(controller, engine) { LocalAiTurnController(controller, engine) }
    var viewState by remember { mutableStateOf(controller.viewState) }
    var aiConfiguration by remember(mode, humanDisc, dataManager, settingsStore) {
        mutableStateOf(
            if (mode == LocalMatchMode.AI) {
                dataManager.aiMatchConfiguration(settingsStore.aiMatchSettings())
            } else {
                null
            },
        )
    }
    var saveError by remember { mutableStateOf<String?>(null) }
    var confirmResign by remember { mutableStateOf(false) }
    var matchGeneration by remember(mode, humanDisc) { mutableStateOf(0) }
    val saveStates by persistence.saveStates.collectAsState()
    DisposableEffect(controller, persistence) {
        val closeable = controller.observe { next ->
            viewState = next
            next.completedRecord?.let(persistence::enqueue)
        }
        onDispose { closeable.close() }
    }
    LaunchedEffect(controller, matchGeneration, viewState.game, viewState.completedRecord, aiConfiguration) {
        if (mode == LocalMatchMode.AI && viewState.aiDisc == viewState.game.currentPlayer &&
            !viewState.aiThinking && viewState.completedRecord == null && viewState.game.status is com.example.othello.game.GameStatus.InProgress
        ) {
            try {
                aiTurnController.play(requireNotNull(aiConfiguration).moveSettings)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                saveError = localizeUserMessage(context, failure.message) ?: context.getString(R.string.ai_match_unavailable)
            }
        }
    }
    DisposableEffect(aiTurnController) {
        onDispose { aiTurnController.cancel() }
    }
    fun undoMove() {
        if (!viewState.canUndo) return
        if (mode == LocalMatchMode.AI) aiTurnController.cancelForUndo()
        controller.undo()?.let { result ->
            result.invalidatedRecord?.let { persistence.discard(it.localId) }
            saveError = null
            confirmResign = false
        }
    }
    fun resetMatch() {
        if (mode == LocalMatchMode.AI) {
            aiTurnController.cancel()
            aiConfiguration = dataManager.aiMatchConfiguration(settingsStore.aiMatchSettings())
        }
        controller.reset()
        matchGeneration++
        saveError = null
        confirmResign = false
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text(appString(R.string.back)) }
            Spacer(Modifier.weight(1f))
            Text(appString(if (mode == LocalMatchMode.AI) R.string.play_against_ai else R.string.two_player_match), style = MaterialTheme.typography.titleLarge)
        }
        ScoreHeader(viewState.game)
        LocalOthelloBoard(viewState, controller)
        Text(localMatchStatusText(viewState.message), style = MaterialTheme.typography.titleMedium, modifier = Modifier.align(Alignment.CenterHorizontally))
        if (viewState.aiThinking) Text(appString(R.string.ai_thinking), modifier = Modifier.align(Alignment.CenterHorizontally))
        aiConfiguration?.let { AiMatchConditions(it, viewState.undoUsed) }
        localizeUserMessage(context, viewState.error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        saveError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        viewState.completedRecord?.let { record ->
            when (saveStates[record.localId]?.status) {
                LocalRecordSaveStatus.SAVED -> Text(appString(R.string.local_record_saved))
                LocalRecordSaveStatus.FAILED -> {
                    Text(
                        localizeUserMessage(context, saveStates[record.localId]?.errorMessage) ?: appString(R.string.local_record_save_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedButton(onClick = { persistence.retry(record.localId) }) { Text(appString(R.string.retry_save)) }
                }
                LocalRecordSaveStatus.PENDING,
                LocalRecordSaveStatus.SAVING,
                null -> Text(appString(R.string.local_record_saving))
                LocalRecordSaveStatus.DISCARDING,
                LocalRecordSaveStatus.DISCARDED,
                LocalRecordSaveStatus.DISCARD_FAILED -> Unit
            }
        }
        OutlinedButton(
            onClick = ::undoMove,
            enabled = viewState.canUndo,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(appString(R.string.undo_move)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { confirmResign = true },
                enabled = viewState.finishReason == null && !viewState.aiThinking,
                modifier = Modifier.weight(1f),
            ) { Text(appString(R.string.resign)) }
            Button(onClick = ::resetMatch, modifier = Modifier.weight(1f)) { Text(appString(R.string.new_match)) }
        }
    }
    if (confirmResign) {
        AlertDialog(
            onDismissRequest = { confirmResign = false },
            title = { Text(appString(R.string.resign_confirm_title)) },
            text = { Text(appString(R.string.local_resign_text)) },
            confirmButton = {
                ChanrivaDangerButton(onClick = { confirmResign = false; controller.resign(if (mode == LocalMatchMode.AI) humanDisc else viewState.game.currentPlayer) }) { Text(appString(R.string.resign_action)) }
            },
            dismissButton = { OutlinedButton(onClick = { confirmResign = false }) { Text(appString(R.string.continue_label)) } },
        )
    }
}

@Composable
private fun LocalAiSetupScreen(
    dataManager: EdaxDataManager,
    settingsStore: EdaxSettingsStore,
    selectedDisc: Disc,
    onDiscSelected: (Disc) -> Unit,
    onBack: () -> Unit,
    onOpenCommonSettings: () -> Unit,
    onStart: () -> Unit,
) {
    val status = remember { dataManager.commonDataStatus() }
    val aiSettings = remember { settingsStore.aiMatchSettings() }
    val ready = status.nativeAvailable && status.evaluationData != null
    Column(Modifier.fillMaxSize().padding(ChanrivaSpacing.page), verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.section)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text(appString(R.string.back)) }
            Spacer(Modifier.weight(1f))
            Text(appString(R.string.play_against_ai), style = MaterialTheme.typography.titleLarge)
        }
        Text(appString(R.string.user_color))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onDiscSelected(Disc.BLACK) }, modifier = Modifier.weight(1f)) { Text(if (selectedDisc == Disc.BLACK) appString(R.string.black_checked) else appString(R.string.black)) }
            OutlinedButton(onClick = { onDiscSelected(Disc.WHITE) }, modifier = Modifier.weight(1f)) { Text(if (selectedDisc == Disc.WHITE) appString(R.string.white_checked) else appString(R.string.white)) }
        }
        Text(appString(R.string.ai_level, aiSettings.level))
        if (!ready) {
            Text(
                when {
                    !status.nativeAvailable -> appString(R.string.edax_engine_unavailable)
                    status.evaluationData == null -> appString(R.string.analysis_data_not_set)
                    else -> appString(R.string.ai_match_unavailable)
                },
                color = MaterialTheme.colorScheme.error,
            )
            if (status.evaluationData == null) {
                ChanrivaNavigationRow(
                    title = appString(R.string.set_evaluation_data),
                    onClick = onOpenCommonSettings,
                )
            }
        }
        ChanrivaNavigationRow(
            title = appString(R.string.start_match),
            onClick = if (ready) onStart else null,
            emphasized = true,
        )
    }
}

@Composable
internal fun LocalOthelloBoard(viewState: LocalMatchViewState, controller: LocalMatchController) {
    val canPlay = !viewState.aiThinking && viewState.finishReason == null &&
        viewState.game.status is com.example.othello.game.GameStatus.InProgress &&
        (viewState.mode == LocalMatchMode.HUMAN || viewState.game.currentPlayer == viewState.humanDisc)
    CoordinateBoard { position, cellModifier ->
        val disc = viewState.game.board[position]
        val legal = canPlay && position in viewState.game.legalMoves
        Box(
            cellModifier.clickable(enabled = legal) { controller.play(position) },
            contentAlignment = Alignment.Center,
        ) {
            if (disc != Disc.EMPTY) Box(
                Modifier
                    .size(34.dp)
                    .background(if (disc == Disc.BLACK) ChanrivaColors.blackDisc else ChanrivaColors.whiteDisc, CircleShape)
                    .border(1.dp, ChanrivaColors.discOutline, CircleShape),
            )
            else if (legal) Box(Modifier.size(10.dp).background(ChanrivaColors.legalMove, CircleShape))
        }
    }
}

@Composable
private fun ScoreHeader(viewState: LocalMatchViewState) = ScoreHeader(viewState.game)

@Composable
internal fun ScoreHeader(game: com.example.othello.game.GameState, status: String? = null) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(ChanrivaSpacing.card)) {
            Text(appString(R.string.black_count, game.board.count(Disc.BLACK)), modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(appString(R.string.white_count, game.board.count(Disc.WHITE)), modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(appString(R.string.ply_count, game.ply), modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(status.orEmpty(), modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun OthelloBoard(viewState: LocalMatchViewState, controller: LocalMatchController) {
    CoordinateBoard { position, cellModifier ->
        val disc = viewState.game.board[position]
        val legal = position in viewState.game.legalMoves
        Box(
            modifier = cellModifier
                .semantics { contentDescription = position.accessibilityLabel(disc, legal) }
                .clickable(enabled = legal) { controller.play(position) },
            contentAlignment = Alignment.Center,
        ) {
            if (disc != Disc.EMPTY) Box(
                Modifier
                    .size(34.dp)
                    .background(if (disc == Disc.BLACK) ChanrivaColors.blackDisc else ChanrivaColors.whiteDisc, CircleShape)
                    .border(1.dp, ChanrivaColors.discOutline, CircleShape),
            )
            else if (legal) Box(Modifier.size(10.dp).background(ChanrivaColors.legalMove, CircleShape))
        }
    }
}

private fun Position.accessibilityLabel(disc: Disc, legal: Boolean): String {
    val coordinate = coordinateLabel()
    val state = when (disc) {
        Disc.BLACK -> "黒石"
        Disc.WHITE -> "白石"
        Disc.EMPTY -> if (legal) "合法手" else "空き"
    }
    return "$coordinate、$state"
}
