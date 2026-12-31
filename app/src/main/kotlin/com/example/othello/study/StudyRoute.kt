package com.example.othello.study

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.othello.OthelloApplication
import com.example.othello.analysis.edax.EdaxDataManager
import com.example.othello.analysis.edax.EdaxSettingsStore
import com.example.othello.analysis.edax.ProductionAnalysisEngine
import com.example.othello.board.ActiveMatches
import com.example.othello.designsystem.StudyTheme
import com.example.othello.records.LocalGameRecord
import com.example.othello.review.PositionReviewRecord
import com.example.othello.review.PositionReviewSession
import com.example.othello.review.ReviewSession
import com.example.othello.storage.LocalRecordSaveStatus
import com.example.othello.study.about.AboutScreen
import com.example.othello.study.about.EdaxLicenseScreen
import com.example.othello.study.about.MoreScreen
import com.example.othello.study.about.OpenSourceLicensesScreen
import com.example.othello.study.about.OtherOssLicensesScreen
import com.example.othello.study.position.PositionReviewHomeScreen
import com.example.othello.study.position.PositionReviewInputScreen
import com.example.othello.study.position.PositionReviewScreen
import com.example.othello.study.review.GameRecordsScreen
import com.example.othello.study.review.GameReviewScreen
import com.example.othello.study.review.toReviewInput
import com.example.othello.study.settings.AudioSettingsStore
import com.example.othello.study.settings.CommonSettingsScreen
import com.example.othello.study.settings.MatchSettingsScreen
import com.example.othello.study.settings.ReviewSettingsScreen
import com.example.othello.study.theory.TheoryExplorationScreen
import com.example.othello.study.twoplayer.TwoPlayerMatchScreen
import com.example.othello.ui.rememberExternalLink
import java.util.UUID
import kotlinx.coroutines.launch

private data class PositionReviewWorkspace(
    val id: String,
    val title: String,
    val createdAtEpochMillis: Long,
    val session: PositionReviewSession,
)

@Composable
internal fun StudyRoute(
    matches: ActiveMatches,
    initialReview: LocalGameRecord? = null,
    onExit: (String?) -> Unit,
) {
    StudyTheme { StudyContent(matches, initialReview, onExit) }
}

@Composable
private fun StudyContent(matches: ActiveMatches, initialReview: LocalGameRecord?, onExit: (String?) -> Unit) {
    val context = LocalContext.current
    val openLink = rememberExternalLink()
    val application = context.applicationContext as OthelloApplication
    val audioSettings = remember { AudioSettingsStore(context) }
    val analysisDataManager = remember { EdaxDataManager(context) }
    val edaxSettings = remember { EdaxSettingsStore(context) }
    val analysisEngine = remember { ProductionAnalysisEngine() }
    val localRecordStore = application.localGameRecordStore
    val positionReviewStore = application.positionReviewStore
    val theorySessionStore = application.theorySessionStore
    val theorySessionPersistence = application.theorySessionPersistence.coordinator
    val theoryAnalysisCache = application.theoryAnalysisCache
    val localRecordPersistence = application.localGameRecordPersistence.coordinator
    val localRecordSaveStates by localRecordPersistence.saveStates.collectAsState()
    var destination by remember(initialReview?.localId) {
        mutableStateOf(
            when {
                initialReview != null -> StudyDestination.REVIEW
                matches.twoPlayer != null -> StudyDestination.TWO_PLAYER
                else -> StudyDestination.STUDY_HOME
            },
        )
    }
    var selectedReviewInput by remember(initialReview?.localId) {
        mutableStateOf(initialReview?.toReviewInput(context))
    }
    val selectedReviewSession = remember(selectedReviewInput?.id) {
        selectedReviewInput?.let { input ->
            ReviewSession(input).apply {
                initialReview?.playerDisc?.let(::seekBeforeLastMoveBy)
            }
        }
    }
    var positionReviewWorkspace by remember { mutableStateOf<PositionReviewWorkspace?>(null) }
    var commonSettingsBackDestination by remember { mutableStateOf(StudyDestination.STUDY_HOME) }
    val scope = rememberCoroutineScope()

    fun openCommonSettings() {
        commonSettingsBackDestination = destination
        destination = StudyDestination.COMMON_SETTINGS
    }

    // Resolve the destination at the time of the back action, including after re-entry.
    val goBack: () -> Unit = {
        val parent = backDestination(destination, commonSettingsBackDestination)
        when {
            parent == null -> onExit(null)
            destination == StudyDestination.REVIEW && initialReview != null ->
                onExit(selectedReviewInput?.localMemo)
            else -> {
                if (destination == StudyDestination.REVIEW) selectedReviewInput = null
                if (destination == StudyDestination.TWO_PLAYER) matches.leave()
                destination = parent
            }
        }
    }

    BackHandler(enabled = destination != StudyDestination.STUDY_HOME, onBack = goBack)
    if (destination == StudyDestination.STUDY_HOME) {
        val failedLocalRecordSaves = localRecordSaveStates.values.filter {
            it.status == LocalRecordSaveStatus.FAILED ||
                it.status == LocalRecordSaveStatus.DISCARD_FAILED
        }
        StudyHomeScreen(
            onBack = goBack,
            failedLocalRecordSaveCount = failedLocalRecordSaves.size,
            onRetryFailedLocalRecords = {
                failedLocalRecordSaves.forEach { failed ->
                    localRecordPersistence.retry(failed.localId)
                }
            },
            onLocalHumanStart = {
                matches.startTwoPlayer()
                destination = StudyDestination.TWO_PLAYER
            },
            onPositionReview = { destination = StudyDestination.POSITION_REVIEW_HOME },
            onTheoryExploration = { destination = StudyDestination.THEORY_EXPLORATION },
            onGameRecords = { destination = StudyDestination.GAME_RECORDS },
            onMatchSettings = { destination = StudyDestination.MATCH_SETTINGS },
            onReviewSettings = { destination = StudyDestination.REVIEW_SETTINGS },
            onCommonSettings = ::openCommonSettings,
            onMore = { destination = StudyDestination.MORE },
        )
        return
    }
    Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Box(Modifier.fillMaxSize()) {
            when (destination) {
                StudyDestination.TWO_PLAYER -> TwoPlayerMatchScreen(
                    controller = checkNotNull(matches.twoPlayer),
                    persistence = localRecordPersistence,
                    onBack = goBack,
                )
                StudyDestination.THEORY_EXPLORATION -> TheoryExplorationScreen(
                    sessionStore = theorySessionStore,
                    persistence = theorySessionPersistence,
                    analysisCache = theoryAnalysisCache,
                    dataManager = analysisDataManager,
                    settingsStore = edaxSettings,
                    engine = analysisEngine,
                    onBack = goBack,
                    onOpenCommonSettings = ::openCommonSettings,
                )
                StudyDestination.POSITION_REVIEW_HOME -> PositionReviewHomeScreen(
                    store = positionReviewStore,
                    onBack = goBack,
                    onNew = {
                        positionReviewWorkspace = null
                        destination = StudyDestination.POSITION_REVIEW_INPUT
                    },
                    onOpen = { record: PositionReviewRecord ->
                        positionReviewWorkspace = PositionReviewWorkspace(
                            id = record.id,
                            title = record.title,
                            createdAtEpochMillis = record.createdAtEpochMillis,
                            session = PositionReviewSession(record),
                        )
                        destination = StudyDestination.POSITION_REVIEW
                    },
                )
                StudyDestination.POSITION_REVIEW_INPUT -> PositionReviewInputScreen(
                    onBack = goBack,
                    onStart = { board, side, title ->
                        val now = System.currentTimeMillis()
                        positionReviewWorkspace = PositionReviewWorkspace(
                            id = UUID.randomUUID().toString(),
                            title = title,
                            createdAtEpochMillis = now,
                            session = PositionReviewSession(board, side),
                        )
                        destination = StudyDestination.POSITION_REVIEW
                    },
                )
                StudyDestination.POSITION_REVIEW -> {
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
                        onBack = goBack,
                        onOpenCommonSettings = ::openCommonSettings,
                        onSaved = { savedTitle ->
                            positionReviewWorkspace = workspace.copy(title = savedTitle)
                        },
                    )
                }
                StudyDestination.GAME_RECORDS -> GameRecordsScreen(
                    localStore = localRecordStore,
                    onBack = goBack,
                    onReview = {
                        selectedReviewInput = it
                        destination = StudyDestination.REVIEW
                    },
                )
                StudyDestination.REVIEW -> GameReviewScreen(
                    input = requireNotNull(selectedReviewInput),
                    review = requireNotNull(selectedReviewSession),
                    dataManager = analysisDataManager,
                    settingsStore = edaxSettings,
                    engine = analysisEngine,
                    localStore = localRecordStore,
                    onBack = goBack,
                    officialOnly = initialReview != null,
                    onOpenCommonSettings = ::openCommonSettings,
                    // A failed or pending write must never block replay or create a second record.
                    onSaveMemo = if (initialReview != null &&
                        localRecordSaveStates[initialReview.localId]?.status != LocalRecordSaveStatus.SAVED
                    ) null else { memo ->
                        val input = requireNotNull(selectedReviewInput)
                        localRecordStore.updateMemo(requireNotNull(input.localRecordId), memo)
                        selectedReviewInput = input.copy(localMemo = memo)
                    },
                )
                StudyDestination.MATCH_SETTINGS -> MatchSettingsScreen(
                    onBack = goBack,
                    audioSettings = audioSettings,
                )
                StudyDestination.REVIEW_SETTINGS -> ReviewSettingsScreen(
                    settingsStore = edaxSettings,
                    onBack = goBack,
                )
                StudyDestination.COMMON_SETTINGS -> CommonSettingsScreen(
                    manager = analysisDataManager,
                    onDataChanged = {
                        analysisEngine.clearCache()
                        scope.launch { theoryAnalysisCache.clear() }
                    },
                    onBack = goBack,
                )
                StudyDestination.MORE -> MoreScreen(
                    onBack = goBack,
                    onLegacyDeletion = { openLink("https://chanriva.shinp-studio.com/account-deletion") },
                    onAbout = { destination = StudyDestination.ABOUT },
                )
                StudyDestination.ABOUT -> AboutScreen(
                    onBack = goBack,
                    onPrivacy = { openLink("https://chanriva.shinp-studio.com/privacy") },
                    onLicenses = { destination = StudyDestination.OSS_LICENSES },
                )
                StudyDestination.OSS_LICENSES -> OpenSourceLicensesScreen(
                    onBack = goBack,
                    onEdax = { destination = StudyDestination.EDAX_LICENSE },
                    onOtherOss = { destination = StudyDestination.OTHER_OSS_LICENSES },
                )
                StudyDestination.EDAX_LICENSE -> EdaxLicenseScreen(
                    onBack = goBack,
                )
                StudyDestination.OTHER_OSS_LICENSES -> OtherOssLicensesScreen(
                    onBack = goBack,
                )
                StudyDestination.STUDY_HOME -> Unit // Rendered above with its own insets.
            }
        }
    }
}
