package com.example.othello.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.othello.R
import com.example.othello.designsystem.ChanrivaColors
import com.example.othello.designsystem.ChanrivaSpacing
import com.example.othello.game.Disc
import com.example.othello.match.LocalMatchController
import com.example.othello.match.LocalMatchMode
import com.example.othello.match.LocalMatchViewState
import com.example.othello.ui.appString

@Composable
internal fun MatchBoard(viewState: LocalMatchViewState, controller: LocalMatchController) {
    val canPlay = !viewState.aiThinking && viewState.finishReason == null &&
        viewState.game.status is com.example.othello.game.GameStatus.InProgress &&
        (viewState.mode == LocalMatchMode.HUMAN || viewState.game.currentPlayer == viewState.humanDisc)
    CoordinateBoard { position, cellModifier ->
        val disc = viewState.game.board[position]
        val legal = canPlay && position in viewState.game.legalMoves
        Box(
            cellModifier.clickable(enabled = legal) { controller.play(position) },
            contentAlignment = Alignment.Center,
        ) {
            if (disc != Disc.EMPTY) Box(
                Modifier
                    .size(34.dp)
                    .background(if (disc == Disc.BLACK) ChanrivaColors.blackDisc else ChanrivaColors.whiteDisc, CircleShape)
                    .border(1.dp, ChanrivaColors.discOutline, CircleShape),
            )
            else if (legal) Box(Modifier.size(10.dp).background(ChanrivaColors.legalMove, CircleShape))
        }
    }
}

@Composable
internal fun ScoreHeader(game: com.example.othello.game.GameState) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(ChanrivaSpacing.card)) {
            Text(appString(R.string.black_count, game.board.count(Disc.BLACK)), modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(appString(R.string.white_count, game.board.count(Disc.WHITE)), modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(appString(R.string.ply_count, game.ply), modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
