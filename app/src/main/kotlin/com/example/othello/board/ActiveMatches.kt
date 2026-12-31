package com.example.othello.board

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.example.othello.game.Disc
import com.example.othello.match.LocalMatchController
import com.example.othello.match.LocalMatchMode
import com.example.othello.opponents.catalog.PlayerKey
import com.example.othello.opponents.match.OpponentMatchHighlightTracker
import com.example.othello.opponents.match.OpponentMatchResult

/** Activity-scoped. Only a configuration change may resume a board; leaving the match releases it. */
internal class ActiveMatches : ViewModel() {
    var twoPlayer: LocalMatchController? = null
        private set
    var opponent: OpponentSession? = null
        private set

    fun startTwoPlayer() {
        leave()
        twoPlayer = LocalMatchController(LocalMatchMode.HUMAN, Disc.BLACK)
    }

    fun opponentFor(key: PlayerKey, name: String): OpponentSession {
        opponent?.takeIf { it.key == key }?.let { return it }
        leave()
        return OpponentSession(key, name).also { opponent = it }
    }

    fun leave() {
        opponent?.controller?.cancelAiTurn()
        opponent = null
        twoPlayer = null
    }
}

// Engines and observers belong to the composition. Retain only the game and its result.
internal class OpponentSession(val key: PlayerKey, name: String) {
    val controller = LocalMatchController(LocalMatchMode.AI, Disc.BLACK, aiOpponentName = name)
    val highlights = OpponentMatchHighlightTracker()
    val result = mutableStateOf<OpponentMatchResult?>(null)
    val reviewing = mutableStateOf(false)
    var memo: String? = null
}
