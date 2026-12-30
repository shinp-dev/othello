package com.example.othello.opponents.match

import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class OpponentSelectionLayoutContractTest {
    private val source = File("src/main/kotlin/com/example/othello/opponents/match/OpponentMatchScreen.kt").readText()

    @Test
    fun opponentMatchDoesNotOfferNewMatchDuringPlay() {
        val matchStart = source.indexOf("private fun OpponentMatchScreen")
        val matchEnd = source.indexOf("private fun LocalGameRecord.humanOutcome", matchStart)
        val match = source.substring(matchStart, matchEnd)

        assertFalse("R.string.new_match" in match)
        assertTrue("R.string.opponent_ai_exit_title" in match)
    }
}
