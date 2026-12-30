package com.example.othello.records

import com.example.othello.game.CanonicalMoves
import com.example.othello.game.Disc
import com.example.othello.game.GameState
import com.example.othello.game.MoveOutcome
import com.example.othello.game.Position

enum class FinishReason { NORMAL, RESIGNATION, TIMEOUT, DISCONNECT, DISPUTED }
enum class MatchResult { BLACK_WIN, WHITE_WIN, DRAW }

enum class LocalRecordType { LOCAL_HUMAN, LOCAL_AI, RESEARCH_LINE, ONLINE_SAVED, PEOPLE_PLAY }

/** A device-only record, including copies saved by previous app versions. */
data class LocalGameRecord(
    val localId: String,
    val moves: List<Position?>,
    val createdAtEpochMillis: Long,
    val type: LocalRecordType,
    val result: MatchResult? = null,
    val finishReason: FinishReason? = null,
    val playerDisc: Disc? = null,
    val sourceMatchId: String? = null,
    /** Optional device-only study memo. It is never sent to Supabase or Research. */
    val memo: String? = null,
    val peoplePlay: PeoplePlayLocalMetadata? = null,
    /** Display name at match time, independent of later pack changes or removal. */
    val aiOpponentName: String? = null,
) {
    init {
        require(localId.isNotBlank())
        require(moves.size <= 120)
        require((result == null) == (finishReason == null)) { "result and finishReason must be provided together" }
        require(type != LocalRecordType.ONLINE_SAVED || !sourceMatchId.isNullOrBlank()) {
            "online-saved records require sourceMatchId"
        }
        require((type == LocalRecordType.PEOPLE_PLAY) == (peoplePlay != null)) {
            "people-play records require structured People Play metadata"
        }
        require(type != LocalRecordType.PEOPLE_PLAY || (result == null && finishReason == null && sourceMatchId == null)) {
            "People Play outcomes must not alter legacy match-result fields"
        }
        replay(moves)
    }

    val canonicalMoves: String get() = CanonicalMoves.encode(moves)
    val isAiGame: Boolean get() = type == LocalRecordType.LOCAL_AI

    companion object {
        fun replay(moves: List<Position?>): List<GameState> {
            val states = mutableListOf(GameState())
            moves.forEach { move ->
                val outcome = if (move == null) states.last().pass() else states.last().play(move)
                states += when (outcome) {
                    is MoveOutcome.Played -> outcome.state
                    is MoveOutcome.Passed -> outcome.state
                    is MoveOutcome.Rejected -> error("invalid local move at ply ${states.lastIndex}")
                }
            }
            return states
        }
    }
}
