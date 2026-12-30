package com.example.othello.tips

import com.example.othello.game.Position

internal fun tipPosition(notation: String): Position {
    require(notation.length == 2) { "Tip coordinate must use a1-h8 notation: $notation" }
    val column = notation[0].lowercaseChar() - 'a'
    val row = notation[1].digitToIntOrNull()?.minus(1) ?: -1
    require(row in 0..7 && column in 0..7) { "Tip coordinate is outside a1-h8: $notation" }
    return Position(row, column)
}
