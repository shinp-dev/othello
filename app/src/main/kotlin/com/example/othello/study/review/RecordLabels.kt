package com.example.othello.study.review

import com.example.othello.R
import com.example.othello.records.FinishReason
import com.example.othello.records.LocalGameRecord
import com.example.othello.records.LocalRecordType
import com.example.othello.records.MatchResult
import com.example.othello.records.PeoplePlayLocalColor
import com.example.othello.records.PeoplePlayLocalFinishReason
import com.example.othello.records.PeoplePlayLocalMetadata
import com.example.othello.records.PeoplePlayLocalResult
import com.example.othello.review.ReviewInput

internal fun MatchResult.userLabel(context: android.content.Context): String = when (this) {
    MatchResult.BLACK_WIN -> context.getString(R.string.black_win)
    MatchResult.WHITE_WIN -> context.getString(R.string.white_win)
    MatchResult.DRAW -> context.getString(R.string.result_draw)
}

internal fun FinishReason.userLabel(context: android.content.Context): String = when (this) {
    FinishReason.NORMAL -> context.getString(R.string.finish_normal)
    FinishReason.RESIGNATION -> context.getString(R.string.finish_resignation)
    FinishReason.TIMEOUT -> context.getString(R.string.finish_timeout)
    FinishReason.DISCONNECT -> context.getString(R.string.finish_disconnect)
    FinishReason.DISPUTED -> context.getString(R.string.finish_disputed)
}

internal fun LocalGameRecord.toReviewInput(context: android.content.Context): ReviewInput = ReviewInput(
    id = localId,
    moves = moves,
    title = if (isAiGame) displayLabel(context) else type.reviewTitle(context),
    result = result,
    finishReason = finishReason,
    finishedAtEpochMillis = createdAtEpochMillis,
    localRecordId = localId,
    localMemo = memo,
)

internal fun LocalGameRecord.displayLabel(context: android.content.Context): String = when (type) {
    LocalRecordType.LOCAL_HUMAN -> context.getString(R.string.human_record)
    LocalRecordType.LOCAL_AI -> aiOpponentName?.takeIf { it.isNotBlank() }
        ?.let { context.getString(R.string.ai_record_name, it) } ?: "AI"
    LocalRecordType.RESEARCH_LINE -> context.getString(R.string.variation_record)
    LocalRecordType.ONLINE_SAVED -> context.getString(R.string.online_match_saved)
    LocalRecordType.PEOPLE_PLAY -> context.getString(R.string.people_play_record)
}

private fun LocalRecordType.reviewTitle(context: android.content.Context): String = when (this) {
    LocalRecordType.ONLINE_SAVED -> context.getString(R.string.online_match_saved)
    LocalRecordType.PEOPLE_PLAY -> context.getString(R.string.people_play_record)
    else -> context.getString(R.string.offline_record)
}

internal fun PeoplePlayLocalMetadata.resultLabel(context: android.content.Context): String {
    val outcome = when (result) {
        PeoplePlayLocalResult.BLACK_WIN -> R.string.people_play_outcome_black_win
        PeoplePlayLocalResult.WHITE_WIN -> R.string.people_play_outcome_white_win
        PeoplePlayLocalResult.DRAW -> R.string.people_play_outcome_draw
        PeoplePlayLocalResult.NO_CONTEST -> R.string.people_play_outcome_no_contest
    }
    val reason = when (finishReason) {
        PeoplePlayLocalFinishReason.NORMAL -> R.string.people_play_reason_normal
        PeoplePlayLocalFinishReason.TIMEOUT -> R.string.people_play_reason_timeout
        PeoplePlayLocalFinishReason.DISCONNECT -> R.string.people_play_reason_disconnect
        PeoplePlayLocalFinishReason.DESYNC -> R.string.people_play_reason_desync
    }
    return context.getString(R.string.people_play_game_over_format, context.getString(outcome), context.getString(reason))
}

internal fun PeoplePlayLocalMetadata.playerColorLabelRes(): Int = when (playerColor) {
    PeoplePlayLocalColor.BLACK -> R.string.black
    PeoplePlayLocalColor.WHITE -> R.string.white
}

// Only the original record format carries these time controls.
internal fun PeoplePlayLocalMetadata.minutes(): Int = when (timeControl) {
    "TWENTY_MINUTES" -> 20
    "FIFTEEN_MINUTES" -> 15
    "TEN_MINUTES" -> 10
    "FIVE_MINUTES" -> 5
    "THREE_MINUTES" -> 3
    else -> error("Unknown legacy time control")
}
