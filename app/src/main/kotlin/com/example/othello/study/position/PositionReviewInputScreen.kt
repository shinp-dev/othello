package com.example.othello.study.position

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.board.CoordinateBoard
import com.example.othello.board.coordinateLabel
import com.example.othello.designsystem.ChanrivaColors
import com.example.othello.designsystem.ChanrivaScreenHeader
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.game.Board
import com.example.othello.game.Disc
import com.example.othello.game.Position
import com.example.othello.review.POSITION_IMPORT_PROMPT
import com.example.othello.review.POSITION_IMPORT_PROMPT_ENGLISH
import com.example.othello.review.PositionBoardEditor
import com.example.othello.review.PositionImportError
import com.example.othello.review.PositionImportParser
import com.example.othello.review.PositionImportResult
import com.example.othello.review.PositionReviewStartDecision
import com.example.othello.review.PositionReviewStartValidator
import com.example.othello.ui.appString
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun PositionReviewInputScreen(
    onBack: () -> Unit,
    onStart: (Board, Disc, String) -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val defaultTitle = remember { defaultPositionReviewTitle(context) }
    val llmPrompt = if (configuration.locales[0].language == "ja") {
        POSITION_IMPORT_PROMPT
    } else {
        POSITION_IMPORT_PROMPT_ENGLISH
    }
    var showImport by remember { mutableStateOf(false) }
    var loadingImage by remember { mutableStateOf(false) }
    var jsonText by remember { mutableStateOf("") }
    var board by remember { mutableStateOf<Board?>(null) }
    var selectedSide by remember { mutableStateOf<Disc?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var passConfirmation by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            loadingImage = true
            scope.launch {
                try {
                    val detected = withContext(Dispatchers.IO) { readBoardImage(context, uri) }
                    if (detected == null) {
                        error = context.getString(R.string.board_image_not_recognized)
                        message = null
                    } else {
                        board = detected
                        selectedSide = null
                        error = null
                        message = context.getString(R.string.board_image_loaded)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    error = context.getString(R.string.board_image_not_recognized)
                    message = null
                } finally {
                    loadingImage = false
                }
            }
        }
    }

    fun startOrConfirmPass() {
        val currentBoard = board ?: return
        val side = selectedSide ?: return
        when (PositionReviewStartValidator.evaluate(currentBoard, side)) {
            is PositionReviewStartDecision.Ready -> onStart(currentBoard, side, defaultTitle)
            is PositionReviewStartDecision.RequiresPass -> passConfirmation = true
            PositionReviewStartDecision.Finished -> error = context.getString(R.string.position_cannot_start_finished)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ChanrivaSpacing.page),
        verticalArrangement = Arrangement.spacedBy(ChanrivaSpacing.compact),
    ) {
        ChanrivaScreenHeader(appString(R.string.new_position_review), onBack, backLabel = appString(R.string.back))
        if (board == null && !loadingImage) {
            Button(onClick = {
                board = Board.initial()
                selectedSide = null
                showImport = false
                error = null
                message = null
            }, modifier = Modifier.fillMaxWidth()) { Text(appString(R.string.manual_board_entry)) }
        }
        OutlinedButton(
            onClick = {
                try {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (_: android.content.ActivityNotFoundException) {
                    error = context.getString(R.string.board_image_not_recognized)
                }
            },
            enabled = !loadingImage,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(appString(R.string.board_image_import)) }
        Text(appString(R.string.board_image_help), style = MaterialTheme.typography.bodySmall)
        if (loadingImage) {
            Text(appString(R.string.loading))
            return@Column
        }
        OutlinedButton(onClick = { showImport = !showImport }, modifier = Modifier.fillMaxWidth()) {
            Text(appString(if (showImport) R.string.close_details else R.string.import_position_data))
        }
        if (showImport) {
            Text(appString(R.string.llm_prompt_help))
            OutlinedButton(
                onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Chanriva position prompt", llmPrompt))
                    message = context.getString(R.string.llm_prompt_copied)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(appString(R.string.copy_llm_prompt)) }
            OutlinedTextField(
                value = jsonText,
                onValueChange = { jsonText = it },
                label = { Text(appString(R.string.position_json)) },
                minLines = 6,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    when (val parsed = PositionImportParser.parse(jsonText)) {
                        is PositionImportResult.Success -> {
                            board = parsed.position.board
                            showImport = false
                            selectedSide = null
                            error = null
                            message = context.getString(R.string.position_loaded)
                        }
                        is PositionImportResult.Failure -> {
                            error = positionImportErrorMessage(context, parsed.error)
                            message = null
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(appString(R.string.load_position_json)) }
        }
        message?.let { Text(it) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        board?.let { currentBoard ->
            Text(appString(R.string.position_edit_help), style = MaterialTheme.typography.bodySmall)
            EditablePositionBoard(currentBoard) { position ->
                board = PositionBoardEditor.cycle(currentBoard, position)
                error = null
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(appString(R.string.side_to_move), style = MaterialTheme.typography.titleMedium)
                Text(
                    "${appString(R.string.black_count, currentBoard.count(Disc.BLACK))} / " +
                        appString(R.string.white_count, currentBoard.count(Disc.WHITE)),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedSide == Disc.BLACK) {
                    Button(onClick = { selectedSide = Disc.BLACK; error = null }, modifier = Modifier.weight(1f)) {
                        Text(appString(R.string.black_checked))
                    }
                } else {
                    OutlinedButton(onClick = { selectedSide = Disc.BLACK; error = null }, modifier = Modifier.weight(1f)) {
                        Text(appString(R.string.black_to_move))
                    }
                }
                if (selectedSide == Disc.WHITE) {
                    Button(onClick = { selectedSide = Disc.WHITE; error = null }, modifier = Modifier.weight(1f)) {
                        Text(appString(R.string.white_checked))
                    }
                } else {
                    OutlinedButton(onClick = { selectedSide = Disc.WHITE; error = null }, modifier = Modifier.weight(1f)) {
                        Text(appString(R.string.white_to_move))
                    }
                }
            }
            Button(
                onClick = ::startOrConfirmPass,
                enabled = selectedSide != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(appString(R.string.start_position_review)) }
        }
    }

    if (passConfirmation) {
        val side = requireNotNull(selectedSide)
        AlertDialog(
            onDismissRequest = { passConfirmation = false },
            title = { Text(appString(R.string.position_no_legal_moves_title)) },
            text = {
                Text(
                    appString(
                        R.string.position_no_legal_moves_message,
                        appString(if (side == Disc.BLACK) R.string.black else R.string.white),
                        appString(if (side.opponent() == Disc.BLACK) R.string.black_to_move else R.string.white_to_move),
                    ),
                )
            },
            confirmButton = {
                Button(onClick = {
                    passConfirmation = false
                    onStart(requireNotNull(board), side.opponent(), defaultTitle)
                }) { Text(appString(R.string.start_position_review)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { passConfirmation = false }) { Text(appString(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun EditablePositionBoard(board: Board, onCycle: (Position) -> Unit) {
    val context = LocalContext.current
    CoordinateBoard { position, cellModifier ->
        val disc = board[position]
        Box(
            cellModifier
                .semantics {
                    contentDescription = "${position.coordinateLabel()}、" + when (disc) {
                        Disc.BLACK -> context.getString(R.string.black_stone)
                        Disc.WHITE -> context.getString(R.string.white_stone)
                        Disc.EMPTY -> context.getString(R.string.empty_square)
                    }
                }
                .clickable { onCycle(position) },
            contentAlignment = Alignment.Center,
        ) {
            if (disc != Disc.EMPTY) {
                Box(
                    Modifier
                        .size(34.dp)
                        .background(if (disc == Disc.BLACK) ChanrivaColors.blackDisc else ChanrivaColors.whiteDisc, CircleShape)
                        .border(1.dp, ChanrivaColors.discOutline, CircleShape),
                )
            }
        }
    }
}

private fun positionImportErrorMessage(context: android.content.Context, error: PositionImportError): String =
    context.getString(
        when (error) {
        PositionImportError.EMPTY_INPUT -> R.string.position_import_empty
        PositionImportError.INVALID_JSON -> R.string.position_import_invalid_json
        PositionImportError.INVALID_FORMAT -> R.string.position_import_invalid_format
        PositionImportError.INVALID_COORDINATE -> R.string.position_import_invalid_coordinate
        PositionImportError.DUPLICATE_BLACK -> R.string.position_import_duplicate_black
        PositionImportError.DUPLICATE_WHITE -> R.string.position_import_duplicate_white
        PositionImportError.OVERLAPPING_COORDINATE -> R.string.position_import_overlap
        PositionImportError.INVALID_COUNT -> R.string.position_import_invalid_count
        PositionImportError.BLACK_COUNT_MISMATCH -> R.string.position_import_black_count_mismatch
        PositionImportError.WHITE_COUNT_MISMATCH -> R.string.position_import_white_count_mismatch
        PositionImportError.TOO_MANY_DISCS -> R.string.position_import_too_many_discs
        },
    )

private fun defaultPositionReviewTitle(context: android.content.Context): String = context.getString(
    R.string.position_review_default_title,
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault()).format(Instant.now()),
)
