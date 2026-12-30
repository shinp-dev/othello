package com.example.othello.review

import com.example.othello.game.Board
import com.example.othello.game.Disc
import com.example.othello.game.GameState
import com.example.othello.game.MoveOutcome
import com.example.othello.game.Position
import com.example.othello.game.TurnResolver

class PositionReviewSession private constructor(
    val rootState: GameState,
    initialMoves: List<Position>,
    initialCursor: Int,
) {
    constructor(board: Board, sideToMove: Disc) : this(
        rootState = GameState(board = board, currentPlayer = sideToMove),
        initialMoves = emptyList(),
        initialCursor = 0,
    )

    constructor(record: PositionReviewRecord) : this(
        rootState = GameState(board = record.initialBoard, currentPlayer = record.initialSideToMove),
        initialMoves = record.moves,
        initialCursor = record.cursor,
    )

    private val moves = initialMoves.toMutableList()
    private val states = buildStates(rootState, initialMoves).toMutableList()
    var cursor: Int = initialCursor
        private set

    init {
        require(rootState.currentPlayer != Disc.EMPTY)
        require(initialCursor in states.indices)
    }

    val current: GameState get() = states[cursor]
    val history: List<Position> get() = moves.toList()
    val lastIndex: Int get() = states.lastIndex
    val canUndo: Boolean get() = cursor > 0
    val canRedo: Boolean get() = cursor < states.lastIndex

    fun play(position: Position): Boolean {
        val played = current.play(position) as? MoveOutcome.Played ?: return false
        if (cursor < moves.size) {
            moves.subList(cursor, moves.size).clear()
            states.subList(cursor + 1, states.size).clear()
        }
        val resolved = TurnResolver.resolveForcedPasses(played.state).state
        moves += position
        states += resolved
        cursor++
        return true
    }

    fun previous() {
        if (canUndo) cursor--
    }

    fun next() {
        if (canRedo) cursor++
    }

    fun reset() {
        cursor = 0
    }

fun toRecord(
        id: String,
        title: String,
        createdAtEpochMillis: Long,
        updatedAtEpochMillis: Long,
    ): PositionReviewRecord = PositionReviewRecord(
        id = id,
        title = title.trim().ifEmpty { "盤面検討" },
        initialBoard = rootState.board,
        initialSideToMove = rootState.currentPlayer,
        moves = history,
        cursor = cursor,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

    private companion object {
        fun buildStates(root: GameState, moves: List<Position>): List<GameState> {
            val result = mutableListOf(root)
            moves.forEachIndexed { index, move ->
                val played = result.last().play(move) as? MoveOutcome.Played
                    ?: error("saved position review contains an invalid move at index $index")
                result += TurnResolver.resolveForcedPasses(played.state).state
            }
            return result
        }
    }
}
