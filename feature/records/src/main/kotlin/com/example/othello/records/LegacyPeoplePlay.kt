package com.example.othello.records

import kotlinx.serialization.Serializable

@Serializable enum class PeoplePlayLocalResult { BLACK_WIN, WHITE_WIN, DRAW, NO_CONTEST }
@Serializable enum class PeoplePlayLocalFinishReason { NORMAL, TIMEOUT, DISCONNECT, DESYNC }
@Serializable enum class PeoplePlayLocalResultSource { SERVER_MESSAGE, LOCAL_DISCONNECT }
@Serializable enum class PeoplePlayLocalColor { BLACK, WHITE }

/** Retained for reading and updating device-only records saved by older versions. */
@Serializable
data class PeoplePlayLocalMetadata(
    val roomId: String,
    val playedAtEpochMillis: Long,
    val opponentDisplayName: String,
    val playerColor: PeoplePlayLocalColor,
    val timeControl: String,
    val result: PeoplePlayLocalResult,
    val finishReason: PeoplePlayLocalFinishReason,
    val resultSource: PeoplePlayLocalResultSource,
    /** False means [LocalGameRecord.moves] is only the verified prefix before DESYNC. */
    val moveHistoryComplete: Boolean,
) {
    init {
        require(roomId.isNotBlank())
        require(playedAtEpochMillis >= 0)
        require(opponentDisplayName.isNotBlank())
        require(timeControl in setOf("TWENTY_MINUTES", "FIFTEEN_MINUTES", "TEN_MINUTES", "FIVE_MINUTES", "THREE_MINUTES"))
        require((finishReason == PeoplePlayLocalFinishReason.DESYNC) == (result == PeoplePlayLocalResult.NO_CONTEST))
        require(moveHistoryComplete || finishReason == PeoplePlayLocalFinishReason.DESYNC)
        require(resultSource != PeoplePlayLocalResultSource.LOCAL_DISCONNECT ||
            (finishReason == PeoplePlayLocalFinishReason.DISCONNECT && result != PeoplePlayLocalResult.NO_CONTEST))
    }
}
