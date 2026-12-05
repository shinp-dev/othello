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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.othello.game.Position
import java.util.Locale

internal data class PeoplePlayRoomPresentationState(
    @StringRes val roomNameRes: Int = R.string.play_lobby_room_10,
    @DrawableRes val leftPlayerAvatarRes: Int? = R.drawable.play_lobby_icon_adult_man,
    @DrawableRes val rightPlayerAvatarRes: Int? = R.drawable.play_lobby_icon_adult_woman,
    val minutesPerPlayer: Int = 10,
    val leftName: String? = null,
    val rightName: String? = null,
    val selfIsBlack: Boolean? = null,
    val blackToMove: Boolean? = null,
    val remainingMillis: Long? = null,
    val lastMove: Position? = null,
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
    lobbyPeople: Int? = null,
    otherWaitingPeople: Int? = null,
) {
    PeopleBookSystemBars()
    Column(
        Modifier.fillMaxSize().background(PeopleBookPaper)
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).testTag("people_room_screen"),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag("people_room_title_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedButton(onClick = onBack, modifier = Modifier.testTag("people_room_back"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PeopleBookInk)) {
                Text("‹")
            }
            Text(appString(state.roomNameRes), Modifier.weight(1f).testTag("people_room_title"),
                style = MaterialTheme.typography.titleLarge, color = PeopleBookInk,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.testTag("people_room_time")) {
                Text(appString(R.string.people_room_time_minutes, state.minutesPerPlayer),
                    Modifier.testTag("people_room_time_label"), color = PeopleBookCaption,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text(
            if (lobbyPeople != null && otherWaitingPeople != null)
                appString(R.string.people_play_outside_counts, lobbyPeople, otherWaitingPeople)
            else appString(R.string.people_play_presence_unknown),
            Modifier.fillMaxWidth().padding(horizontal = 10.dp).testTag("people_room_presence"),
            color = PeopleBookAccent, style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag("people_room_info_bar"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RoomPlayer(state.leftPlayerAvatarRes, state.leftName, state.leftPlayerDescriptionRes,
                if (state.hasColorAssignment) 1 else null, state.blackToMove == true,
                state.remainingMillis.takeIf { state.selfIsBlack == true }, state.boardCells?.count { it == 1 },
                "left", Modifier.weight(1f))
            RoomPlayer(state.rightPlayerAvatarRes, state.rightName, state.rightPlayerDescriptionRes,
                if (state.hasColorAssignment) 2 else null, state.blackToMove == false,
                state.remainingMillis.takeIf { state.selfIsBlack == false }, state.boardCells?.count { it == 2 },
                "right", Modifier.weight(1f))
        }
        PeoplePlayRoomBoard(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).testTag("people_room_board"),
            boardCells = state.boardCells, legalMoves = state.legalMoves,
            canPlay = state.canPlay, onCellClicked = onCellClicked, lastMove = state.lastMove,
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(appString(if (state.hasColorAssignment) R.string.play_lobby_watching else R.string.people_play_unseated_count, state.watcherAvatarRes.size + state.additionalWatcherCount),
                color = PeopleBookCaption, style = MaterialTheme.typography.bodySmall)
            state.watcherAvatarRes.take(3).forEachIndexed { index, avatar ->
                Image(painterResource(avatar), appString(R.string.people_room_watcher),
                    Modifier.size(22.dp).testTag("people_room_watcher_$index"))
            }
            Text("+${state.additionalWatcherCount}", Modifier.testTag("people_room_watcher_count"),
                color = PeopleBookCaption, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.weight(1f))
            if (state.hasColorAssignment && state.blackToMove != null) {
                Text(appString(if (state.blackToMove) R.string.people_play_black_turn else R.string.people_play_white_turn),
                    color = PeopleBookInk, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.showSeatAction) {
                val take = state.seatActionLabelRes == R.string.people_room_take_seat
                val tag = if (take) "people_room_take_seat" else "people_room_leave_seat"
                Button(onClick = if (take) onTakeSeat else onLeaveSeat,
                    modifier = Modifier.weight(1f).testTag(tag),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PeopleBookAccent, contentColor = PeopleBookLeaf)) {
                    Text(appString(state.seatActionLabelRes), Modifier.testTag("${tag}_label"))
                }
            }
            OutlinedButton(onClick = onExit, modifier = Modifier.weight(1f).testTag("people_room_exit"),
                shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, PeopleBookRule),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PeopleBookInk)) {
                Text(appString(R.string.people_room_exit), Modifier.testTag("people_room_exit_label"))
            }
        }
    }
}

@Composable
private fun RoomPlayer(avatar: Int?, name: String?, description: Int, color: Int?, active: Boolean,
    remaining: Long?, count: Int?, side: String, modifier: Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Row(modifier.background(if (active) PeopleBookTint else PeopleBookLeaf, shape)
        .border(if (active) 2.dp else 1.dp, if (active) PeopleBookAccent else PeopleBookRule, shape)
        .height(58.dp).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            if (avatar != null) Image(painterResource(avatar), appString(description),
                Modifier.fillMaxSize().testTag("people_room_player_$side"), contentScale = ContentScale.Fit)
        }
        Column(Modifier.weight(1f)) {
            Text(name ?: appString(if (avatar == null) R.string.people_play_empty_seat else description),
                color = PeopleBookInk, style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (color != null) {
                    Box(Modifier.size(14.dp).background(if (color == 1) Color(0xFF202020) else Color.White, CircleShape)
                        .border(1.dp, PeopleBookRule, CircleShape)
                        .testTag(if (color == 1) "people_room_disc_black" else "people_room_disc_white"))
                    if (count != null) Text(count.toString(), color = PeopleBookInk)
                }
                if (remaining != null) {
                    val seconds = (remaining.coerceAtLeast(0) + 999) / 1000
                    Text(String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60),
                        color = PeopleBookInk, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

private val RoomGrid = Color(0xFF315043)
private val RoomGreen = Color(0xFF85AC91)
private val RoomBlack = Color(0xFF202421)
private val RoomWhite = Color(0xFFFFFCF5)
private val RoomPreview = listOf("........", "..MB....", "..BWWM..", ".MWBBW.B",
    "...WWBM.", "...BBW..", "...M.MW.", "........")

/** The entire square is the playable grid: no decorative frame consumes the cell area. */
@Composable
internal fun PeoplePlayRoomBoard(
    modifier: Modifier = Modifier, boardCells: List<Int>? = null,
    legalMoves: Set<Position> = emptySet(), canPlay: Boolean = false,
    onCellClicked: (Position) -> Unit = {},
    lastMove: Position? = null,
) {
    Column(modifier.background(RoomGreen).border(1.dp, RoomGrid)) {
        repeat(8) { row ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                repeat(8) { column ->
                    val pos = Position(row, column)
                    val piece = if (boardCells == null) RoomPreview[row][column] else when (boardCells[row * 8 + column]) {
                        1 -> 'B'; 2 -> 'W'; else -> '.'
                    }
                    val marker = piece == 'M' || (piece == '.' && pos in legalMoves)
                    Box(Modifier.weight(1f).fillMaxHeight().background(if (pos == lastMove) Color(0xFFC8D9A8) else RoomGreen).border(0.5.dp, RoomGrid)
                        .clickable(enabled = boardCells == null || (canPlay && pos in legalMoves)) {
                            if (boardCells != null) onCellClicked(pos)
                        }.testTag("people_room_cell_${row + 1}_${column + 1}"),
                        contentAlignment = Alignment.Center) {
                        if (piece == 'B' || piece == 'W') {
                            val kind = if (piece == 'B') "black" else "white"
                            Box(Modifier.fillMaxSize(0.90f)
                                .background(if (piece == 'B') RoomBlack else RoomWhite, CircleShape)
                                .border(1.dp, RoomGrid, CircleShape)
                                .testTag("people_room_${kind}_${row + 1}_${column + 1}"))
                        } else if (marker) {
                            Box(Modifier.fillMaxSize(0.22f).background(RoomGrid, CircleShape)
                                .testTag("people_room_move_${row + 1}_${column + 1}"))
                        }
                    }
                }
            }
        }
    }
}
