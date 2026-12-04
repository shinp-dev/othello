package com.example.othello

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.othello.game.Board
import com.example.othello.game.Disc
import com.example.othello.game.Position

private val LessonSage = Color(0xFFB9C1AA)
private val LessonGrid = Color(0xFF88927B)
private val LessonBlack = Color(0xFF263029)
private val LessonIvory = Color(0xFFFFF6E3)
private val LessonIvoryEdge = Color(0xFF6E775F)
private val LessonMarker = Color(0xFF394735)
private val LessonEmphasis = Color(0xFF784F37)

internal enum class LessonMark { RING, DOT, CROSS, FRAME }
internal data class LessonBoardMarker(val position: Position, val mark: LessonMark)

@Composable
internal fun WinningTipsExampleDiagram(example: StandardTipBoardExample, modifier: Modifier = Modifier) {
    val board = remember(example.moves) { standardTipStateFor(example.moves).board }
    val markers = remember(example) {
        buildList {
            (example.focusSquares - example.frameSquares).forEach {
                add(LessonBoardMarker(standardTipPosition(it), LessonMark.RING))
            }
            example.frameSquares.forEach { add(LessonBoardMarker(standardTipPosition(it), LessonMark.FRAME)) }
            example.warningSquares.forEach { add(LessonBoardMarker(standardTipPosition(it), LessonMark.CROSS)) }
        }
    }
    WinningTipsBoardDiagram(board, markers, modifier)
}

/** A flat, ink-and-paper illustration just for the winning tips chapter. */
@Composable
internal fun WinningTipsBoardDiagram(
    board: Board,
    markers: List<LessonBoardMarker> = emptyList(),
    modifier: Modifier = Modifier,
    miniature: Boolean = false,
) {
    val outer = if (miniature) modifier else modifier.testTag("fantasy-board")
        .background(TipsInset, RoundedCornerShape(7.dp))
        .border(1.dp, TipsRule, RoundedCornerShape(7.dp))
        .padding(6.dp)
    BoxWithConstraints(outer.aspectRatio(1f)) {
        val cellDp = maxWidth / Board.SIZE
        Canvas(Modifier.fillMaxSize().clip(RoundedCornerShape(if (miniature) 3.dp else 2.dp))) {
            val cell = size.width / Board.SIZE
            val grid = if (miniature) 0.45.dp.toPx() else 0.72.dp.toPx()
            val stroke = (cell * 0.055f).coerceAtLeast(1.dp.toPx())
            drawRect(LessonSage)
            drawRect(LessonGrid, style = Stroke(grid * 2))
            for (line in 1 until Board.SIZE) {
                val coordinate = line * cell
                drawLine(LessonGrid, Offset(coordinate, 0f), Offset(coordinate, size.height), grid)
                drawLine(LessonGrid, Offset(0f, coordinate), Offset(size.width, coordinate), grid)
            }
            repeat(Board.SIZE) { row ->
                repeat(Board.SIZE) { column ->
                    val center = Offset((column + 0.5f) * cell, (row + 0.5f) * cell)
                    when (board[Position(row, column)]) {
                        Disc.BLACK -> drawCircle(LessonBlack, cell * 0.33f, center)
                        Disc.WHITE -> {
                            drawCircle(LessonIvoryEdge, cell * 0.34f, center)
                            drawCircle(LessonIvory, cell * 0.31f, center)
                        }
                        Disc.EMPTY -> Unit
                    }
                }
            }
            markers.forEach { marker ->
                val center = Offset((marker.position.column + 0.5f) * cell, (marker.position.row + 0.5f) * cell)
                when (marker.mark) {
                    LessonMark.DOT -> drawCircle(LessonMarker, cell * 0.085f, center)
                    LessonMark.RING -> drawCircle(LessonMarker, cell * 0.20f, center, style = Stroke(stroke))
                    LessonMark.CROSS -> {
                        val arm = cell * 0.14f
                        drawLine(LessonEmphasis, center - Offset(arm, arm), center + Offset(arm, arm), stroke, StrokeCap.Round)
                        drawLine(LessonEmphasis, center - Offset(arm, -arm), center + Offset(arm, -arm), stroke, StrokeCap.Round)
                    }
                    LessonMark.FRAME -> {
                        val inset = cell * 0.42f
                        drawRect(
                            LessonEmphasis, center - Offset(inset, inset), Size(inset * 2, inset * 2),
                            style = Stroke(stroke),
                        )
                    }
                }
            }
        }
        if (!miniature) {
            repeat(Board.SIZE) { row ->
                repeat(Board.SIZE) { column ->
                    val discDescription = when (board[Position(row, column)]) {
                        Disc.BLACK -> "Black disc at $row,$column"
                        Disc.WHITE -> "White disc at $row,$column"
                        Disc.EMPTY -> null
                    }
                    if (discDescription != null) {
                        Box(Modifier.offset(cellDp * column, cellDp * row).size(cellDp)
                            .semantics { contentDescription = discDescription })
                    }
                }
            }
            markers.forEach { marker ->
                Box(Modifier.offset(cellDp * marker.position.column, cellDp * marker.position.row).size(cellDp)
                    .semantics {
                        contentDescription = when (marker.mark) {
                            LessonMark.DOT, LessonMark.RING -> "Highlighted square"
                            LessonMark.FRAME -> "Framed square"
                            LessonMark.CROSS -> "Avoid this square"
                        }
                    })
            }
        }
    }
}