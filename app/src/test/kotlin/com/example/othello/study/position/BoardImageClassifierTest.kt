package com.example.othello.study.position

import com.example.othello.game.Board
import com.example.othello.game.Disc
import com.example.othello.game.GameState
import com.example.othello.game.Position
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class BoardImageClassifierTest {
    @Test fun recognizesEmptyGreenSquareByLowRelativeContrast() {
        assertEquals(Disc.EMPTY, BoardImageClassifier.classifyCell(0.28, 0.32))
        assertEquals(Disc.EMPTY, BoardImageClassifier.classifyCell(0.42, 0.30))
    }

    @Test fun recognizesBlackAndWhiteDiscsRelativeToGreenTile() {
        assertEquals(Disc.BLACK, BoardImageClassifier.classifyCell(0.38, 0.07))
        assertEquals(Disc.WHITE, BoardImageClassifier.classifyCell(0.20, 0.88))
    }

    @Test fun darkBoardRecognizesLargeDiscsAndIgnoresLegalMoveHints() {
        val initial = GameState()
        val legal = initial.legalMoves
        // Match the 34dp discs and 10dp legal-move dots used by MatchBoard.
        for (cell in listOf(30, 35, 39, 46)) {
            val result = BoardImageClassifier.classifyBoard(cell * 8, cell * 8) { x, y ->
                val position = Position(y / cell, x / cell)
                val dx = x % cell + 0.5 - cell / 2.0
                val dy = y % cell + 0.5 - cell / 2.0
                val radius = minOf(17.0, cell / 2.0)
                val distanceSquared = dx * dx + dy * dy
                when {
                    position in legal && distanceSquared <= 25.0 -> 0.65
                    distanceSquared <= radius * radius && initial.board[position] == Disc.BLACK -> 0.076
                    distanceSquared <= radius * radius && initial.board[position] == Disc.WHITE -> 0.94
                    else -> 0.163
                }
            }
            assertEquals(Board.initial(), result, "Cell width $cell")
        }
    }

    @Test fun usesMedianSamplesAndRejectsMissingSamples() {
        assertEquals(Disc.BLACK, BoardImageClassifier.classifyLuminances(
            listOf(0.35, 0.36, 0.38, 0.9), listOf(0.04, 0.05, 0.07, 0.7),
        ))
        assertNull(BoardImageClassifier.classifyLuminances(emptyList(), listOf(0.1)))
    }
}
