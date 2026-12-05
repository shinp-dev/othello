package com.example.othello

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.othello.network.peopleplay.AvatarId
import com.example.othello.network.peopleplay.RoomPhase
import com.example.othello.network.peopleplay.TimeControl


/** Render model shared by live Room projections and screenshot/test samples. */
internal data class PeoplePlayLobbyRoom(
    @StringRes val nameRes: Int,
    @DrawableRes val timeIconRes: Int,
    val minutesPerPlayer: Int,
    val isPlaying: Boolean,
    val participantIconRes: List<Int>,
    val watchers: Int,
    val roomId: String? = null,
) {
    val seatedPlayers: Int get() = participantIconRes.size
}

internal fun samplePeoplePlayLobbyRooms() = listOf(
    PeoplePlayLobbyRoom(R.string.play_lobby_room_20, R.drawable.play_lobby_time_20, 20, false, listOf(R.drawable.play_lobby_icon_adult_man), 2),
    PeoplePlayLobbyRoom(R.string.play_lobby_room_15, R.drawable.play_lobby_time_15, 15, true, listOf(R.drawable.play_lobby_icon_adult_woman, R.drawable.play_lobby_icon_girl), 4),
    PeoplePlayLobbyRoom(R.string.play_lobby_room_10, R.drawable.play_lobby_time_10, 10, false, listOf(R.drawable.play_lobby_icon_staff), 1),
    PeoplePlayLobbyRoom(R.string.play_lobby_room_5, R.drawable.play_lobby_time_5, 5, false, listOf(R.drawable.play_lobby_icon_boy), 3),
    PeoplePlayLobbyRoom(R.string.play_lobby_room_3, R.drawable.play_lobby_time_3, 3, true, listOf(R.drawable.play_lobby_icon_book, R.drawable.play_lobby_icon_adult_man), 5),
)

internal fun PeoplePlayLobbyEntry.toLobbyRoom(): PeoplePlayLobbyRoom {
    val (name, icon, minutes) = when (timeControl) {
        TimeControl.TWENTY_MINUTES -> Triple(R.string.play_lobby_room_20, R.drawable.play_lobby_time_20, 20)
        TimeControl.FIFTEEN_MINUTES -> Triple(R.string.play_lobby_room_15, R.drawable.play_lobby_time_15, 15)
        TimeControl.TEN_MINUTES -> Triple(R.string.play_lobby_room_10, R.drawable.play_lobby_time_10, 10)
        TimeControl.FIVE_MINUTES -> Triple(R.string.play_lobby_room_5, R.drawable.play_lobby_time_5, 5)
        TimeControl.THREE_MINUTES -> Triple(R.string.play_lobby_room_3, R.drawable.play_lobby_time_3, 3)
    }
    val participants = if (phase == RoomPhase.WAITING) listOfNotNull(seats.a, seats.b)
    else listOfNotNull(players?.black, players?.white)
    return PeoplePlayLobbyRoom(
        nameRes = name,
        timeIconRes = icon,
        minutesPerPlayer = minutes,
        isPlaying = phase == RoomPhase.PLAYING,
        participantIconRes = participants.map { it.avatarId.toPeoplePlayAvatarDrawable() },
        watchers = spectatorCount,
        roomId = roomId,
    )
}

internal fun AvatarId.toPeoplePlayAvatarDrawable(): Int = when (this) {
    AvatarId.ADULT_MAN -> R.drawable.play_lobby_icon_adult_man
    AvatarId.ADULT_WOMAN -> R.drawable.play_lobby_icon_adult_woman
    AvatarId.BOY -> R.drawable.play_lobby_icon_boy
    AvatarId.GIRL -> R.drawable.play_lobby_icon_girl
    AvatarId.MAGIC_WAND -> R.drawable.play_lobby_icon_staff
    AvatarId.MAGIC_BOOK -> R.drawable.play_lobby_icon_book
}

@Composable
internal fun PeoplePlayLobbyScreen(
    onBack: () -> Unit,
    onEnterRoom: (PeoplePlayLobbyRoom) -> Unit = {},
    rooms: List<PeoplePlayLobbyRoom> = samplePeoplePlayLobbyRooms(),
    onCreateRoom: () -> Unit = {},
    isOpeningRoom: Boolean = false,
    lobbyOthers: Int? = null,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
) {
    PeopleBookSystemBars()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PeopleBookPaper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PeopleBookHeader(
            title = appString(R.string.people_play_title),
            onBack = onBack,
            titleModifier = Modifier.testTag("play_lobby_title"),
        )
        Text(
            text = appString(R.string.play_lobby_supporting),
            color = PeopleBookCaption,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("play_lobby_supporting"),
        )
        Row(
            Modifier.fillMaxWidth().background(PeopleBookTint, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(lobbyPresenceLabel(lobbyOthers), color = PeopleBookAccent, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).testTag("play_lobby_presence"))
            androidx.compose.material3.TextButton(onClick = onRefresh, enabled = !isRefreshing) {
                Text(appString(R.string.people_lobby_refresh), color = PeopleBookAccent)
            }
        }
        Button(
            onClick = onCreateRoom,
            enabled = !isOpeningRoom,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PeopleBookAccent, contentColor = PeopleBookLeaf),
        ) {
            Text(
                text = appString(R.string.play_lobby_create_table),
                modifier = Modifier.testTag("play_lobby_action_${R.string.play_lobby_create_table}"),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).testTag("play_lobby_room_list"),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (rooms.isEmpty()) item {
                Text(appString(R.string.people_lobby_empty), color = PeopleBookCaption,
                    modifier = Modifier.padding(12.dp))
            }
            items(rooms, key = { it.roomId ?: "preview-${it.nameRes}" }) { room ->
                LobbyRoomCard(room = room, onEnterRoom = onEnterRoom, enabled = !isOpeningRoom)
            }
        }
    }
}

@Composable
private fun LobbyRoomCard(room: PeoplePlayLobbyRoom, onEnterRoom: (PeoplePlayLobbyRoom) -> Unit, enabled: Boolean) {
    val cardShape = RoundedCornerShape(8.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PeopleBookLeaf, cardShape)
            .border(1.dp, PeopleBookRule, cardShape)
            .testTag("play_lobby_room_${room.nameRes}")
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = appString(room.nameRes),
                color = PeopleBookInk,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).testTag("play_lobby_room_name_${room.nameRes}"),
            )
            Text(
                text = appString(when {
                    room.isPlaying -> R.string.play_lobby_status_playing
                    room.seatedPlayers == 1 -> R.string.people_room_waiting
                    room.seatedPlayers == 0 -> R.string.people_room_empty_seat
                    else -> R.string.play_lobby_status_open
                }),
                color = PeopleBookAccent,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .background(PeopleBookTint, RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("play_lobby_status_${room.nameRes}"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    room.participantIconRes.forEachIndexed { index, iconRes ->
                        Image(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(17.dp).testTag("play_lobby_participant_${room.nameRes}_$index"),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Text(
                        text = appString(R.string.play_lobby_seated, room.seatedPlayers),
                        color = PeopleBookCaption,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("play_lobby_seated_${room.nameRes}"),
                    )
                }
                Text(
                    text = appString(R.string.play_lobby_watching, room.watchers),
                    color = PeopleBookCaption,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("play_lobby_watching_${room.nameRes}"),
                )
            }
            OutlinedButton(
                onClick = { onEnterRoom(room) },
                enabled = enabled,
                modifier = Modifier.testTag("play_lobby_enter_${room.nameRes}"),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, PeopleBookAccent),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PeopleBookAccent),
            ) {
                Text(appString(R.string.play_lobby_enter), maxLines = 1)
            }
        }
    }
}

@Composable
internal fun lobbyPresenceLabel(count: Int?): String =
    if (count == null) appString(R.string.people_presence_unknown)
    else appString(R.string.people_lobby_others, count)
