package com.example.othello

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.othello.game.Position

internal data class PeoplePlayRoomPresentationState(
    @StringRes val roomNameRes: Int = R.string.play_lobby_room_10,
    @DrawableRes val leftPlayerAvatarRes: Int? = R.drawable.play_lobby_icon_adult_man,
    @DrawableRes val rightPlayerAvatarRes: Int? = R.drawable.play_lobby_icon_adult_woman,
    val minutesPerPlayer: Int = 10,
    val leftName: String? = null,
    val rightName: String? = null,
    val isPlaying: Boolean = false,
    val isSelfTurn: Boolean = false,
    val selfRemainingMillis: Long? = null,
    val isConnected: Boolean = true,
    val isFinished: Boolean = false,
    val watcherAvatarRes: List<Int> = listOf(
        R.drawable.play_lobby_icon_adult_woman,
        R.drawable.play_lobby_icon_girl,
        R.drawable.play_lobby_icon_staff,
    ),
    val additionalWatcherCount: Int = 3,
    val boardCells: List<Int>? = null,
    val legalMoves: Set<Position> = emptySet(),
    val canPlay: Boolean = false,
    val hasColorAssignment: Boolean = true,
    val showSeatAction: Boolean = true,
    @StringRes val seatActionLabelRes: Int = R.string.people_room_leave_seat,
    @StringRes val leftPlayerDescriptionRes: Int = R.string.people_room_black_player,
    @StringRes val rightPlayerDescriptionRes: Int = R.string.people_room_white_player,
)

@Composable
internal fun PeoplePlayRoomScreen(
    state: PeoplePlayRoomPresentationState = PeoplePlayRoomPresentationState(),
    onBack: () -> Unit,
    onLeaveSeat: () -> Unit = {},
    onTakeSeat: () -> Unit = {},
    onCellClicked: (Position) -> Unit = {},
    onExit: () -> Unit,
    lobbyOthers: Int? = null,
) {
    PeopleBookSystemBars()
    val backDescription = appString(R.string.people_room_back_description)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(PeopleBookPaper)
            .statusBarsPadding().navigationBarsPadding().testTag("people_room_screen"),
    ) {
        val boardSize = minOf(maxWidth - 8.dp, 560.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).testTag("people_room_title_banner"), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack, modifier = Modifier.testTag("people_room_back")) {
                    Text("‹", color = PeopleBookAccent, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { contentDescription = backDescription })
                }
                Text(
                    appString(state.roomNameRes),
                    modifier = Modifier.weight(1f).testTag("people_room_title"),
                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleLarge, color = PeopleBookInk,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp).testTag("people_room_info_bar"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RoomPlayerCard(Modifier.weight(1f), state.leftName, state.leftPlayerAvatarRes, state.leftPlayerDescriptionRes,
                    if (state.hasColorAssignment) R.drawable.people_room_black_disc else null, true)
                RoomPlayerCard(Modifier.weight(1f), state.rightName, state.rightPlayerAvatarRes, state.rightPlayerDescriptionRes,
                    if (state.hasColorAssignment) R.drawable.people_room_white_disc else null, false)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val status = when {
                    !state.isConnected -> R.string.people_room_connecting
                    state.isFinished -> R.string.people_room_finished
                    !state.isPlaying -> R.string.people_room_waiting
                    state.isSelfTurn -> R.string.people_room_your_turn
                    else -> R.string.play_lobby_status_playing
                }
                Text(appString(status), color = PeopleBookAccent, fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                val remaining = state.selfRemainingMillis
                Box(Modifier.testTag("people_room_time")) {
                Text(
                    if (remaining != null && state.isPlaying) {
                        val seconds = (remaining.coerceAtLeast(0) + 999) / 1000
                        "%d:%02d".format(seconds / 60, seconds % 60)
                    } else appString(R.string.people_room_time_minutes, state.minutesPerPlayer),
                    color = PeopleBookInk, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("people_room_time_label"),
                )
                }
            }
            PeoplePlayRoomBoard(
                modifier = Modifier.size(boardSize).border(1.dp, PeopleBookAccent).testTag("people_room_board"),
                boardCells = state.boardCells, legalMoves = state.legalMoves,
                canPlay = state.canPlay, onCellClicked = onCellClicked,
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                state.watcherAvatarRes.take(3).forEachIndexed { index, avatar ->
                    Image(painterResource(avatar), appString(R.string.people_room_watcher),
                        Modifier.size(22.dp).testTag("people_room_watcher_$index"), contentScale = ContentScale.Fit)
                }
                Text(appString(R.string.play_lobby_watching, state.watcherAvatarRes.size + state.additionalWatcherCount),
                    modifier = Modifier.weight(1f).testTag("people_room_watcher_count"),
                    color = PeopleBookCaption, style = MaterialTheme.typography.bodySmall)
                Text(lobbyPresenceLabel(lobbyOthers), color = PeopleBookAccent, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.showSeatAction) {
                    val taking = state.seatActionLabelRes == R.string.people_room_take_seat
                    val tag = if (taking) "people_room_take_seat" else "people_room_leave_seat"
                    Button(onClick = if (taking) onTakeSeat else onLeaveSeat, modifier = Modifier.weight(1f).testTag(tag),
                        shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = PeopleBookAccent, contentColor = PeopleBookLeaf)) {
                        Text(appString(state.seatActionLabelRes), modifier = Modifier.testTag("${tag}_label"))
                    }
                }
                OutlinedButton(onClick = onExit, modifier = Modifier.weight(1f).testTag("people_room_exit"),
                    shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, PeopleBookRule),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PeopleBookInk)) {
                    Text(appString(R.string.people_room_exit), modifier = Modifier.testTag("people_room_exit_label"))
                }
            }
        }
    }
}

@Composable
private fun RoomPlayerCard(
    modifier: Modifier,
    name: String?,
    avatar: Int?,
    description: Int,
    disc: Int?,
    left: Boolean,
) {
    Row(
        modifier.background(PeopleBookLeaf, RoundedCornerShape(8.dp))
            .border(1.dp, PeopleBookRule, RoundedCornerShape(8.dp)).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (avatar != null) Image(painterResource(avatar), appString(description),
            Modifier.size(36.dp).testTag(if (left) "people_room_player_left" else "people_room_player_right"),
            contentScale = ContentScale.Fit)
        if (disc != null) Image(painterResource(disc),
            appString(if (left) R.string.people_room_black_disc_description else R.string.people_room_white_disc_description),
            Modifier.size(18.dp).testTag(if (left) "people_room_disc_black" else "people_room_disc_white"))
        Column(Modifier.weight(1f)) {
            Text(appString(description), color = PeopleBookCaption, style = MaterialTheme.typography.labelSmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(name ?: if (avatar == null) appString(R.string.people_room_empty_seat) else appString(description),
                color = PeopleBookInk, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private const val RoomReferenceBoard = """
........
..MB....
..BWWM..
.MWBBW.B
...WWBM.
...BBW..
...M.MW.
........
"""

/** Uses one normalized grid rectangle for every cell, stone, and marker. */
@Composable
internal fun PeoplePlayRoomBoard(
    modifier: Modifier = Modifier,
    boardCells: List<Int>? = null,
    legalMoves: Set<Position> = emptySet(),
    canPlay: Boolean = false,
    onCellClicked: (Position) -> Unit = {},
) {
    BoxWithConstraints(modifier) {
        Box(Modifier.fillMaxSize().background(Color(0xFF49735A)).testTag("people_room_board_art"))
        val gridLeft = 0.dp
        val gridTop = 0.dp
        val cellWidth = maxWidth / 8f
        val cellHeight = maxHeight / 8f
        val markerSize = minOf(cellWidth, cellHeight) * 0.46f
        val discSize = minOf(cellWidth, cellHeight) * 0.91f
        val rows = if (boardCells == null) RoomReferenceBoard.trimIndent().lines() else null

        for (row in 0 until 8) {
            for (column in 0 until 8) {
                val cellX = gridLeft + cellWidth * column.toFloat()
                val cellY = gridTop + cellHeight * row.toFloat()
                Box(
                    modifier = Modifier
                        .offset(x = cellX, y = cellY)
                        .size(width = cellWidth, height = cellHeight)
                        .border(0.5.dp, Color(0xFF244737))
                        .clickable(enabled = boardCells == null || (canPlay && Position(row, column) in legalMoves)) {
                            if (boardCells != null) onCellClicked(Position(row, column))
                        }
                        .testTag("people_room_cell_${row + 1}_${column + 1}"),
                )

                val piece = if (boardCells == null) rows!![row][column] else when (boardCells[row * 8 + column]) {
                    0 -> '.'
                    1 -> 'B'
                    2 -> 'W'
                    else -> error("Invalid server board cell")
                }
                val showMarker = if (boardCells == null) piece == 'M' else Position(row, column) in legalMoves
                if (piece != '.' || showMarker) {
                    val imageSize = if (showMarker) markerSize else discSize
                    val resource = when (piece) {
                        'B' -> R.drawable.people_room_black_disc
                        'W' -> R.drawable.people_room_white_disc
                        else -> R.drawable.people_room_move_marker
                    }
                    val kind = if (showMarker) "move" else when (piece) {
                        'B' -> "black"
                        'W' -> "white"
                        else -> "move"
                    }
                    Image(
                        painter = painterResource(resource),
                        contentDescription = null,
                        modifier = Modifier
                            .offset(
                                x = cellX + (cellWidth - imageSize) / 2f,
                                y = cellY + (cellHeight - imageSize) / 2f,
                            )
                            .size(imageSize)
                            .testTag("people_room_${kind}_${row + 1}_${column + 1}"),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }
    }
}

