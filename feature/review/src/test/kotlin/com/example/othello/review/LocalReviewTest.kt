package com.example.othello.review

import com.example.othello.game.Position
import com.example.othello.records.LocalGameRecord
import com.example.othello.records.LocalGameRecordJson
import com.example.othello.records.LocalRecordType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class LocalReviewTest {
    @Test
    fun savedVariationReplaysFromInitialPositionWithoutEndingEditing() = runBlocking {
        val input = ReviewInput("local", listOf(Position(2, 3), Position(2, 2)))
        val session = ReviewSession(input)
        session.seek(1)
        session.beginVariation()
        val variationMove = session.current.legalMoves.first { it != input.moves[1] }
        assertTrue(session.playVariation(variationMove))

        val tracker = VariationSaveTracker()
        var encoded = ""
        tracker.save(requireNotNull(session.currentVariationLine)) { line ->
            encoded = LocalGameRecordJson.encode(LocalGameRecord("variation", line, 1, LocalRecordType.RESEARCH_LINE))
        }.getOrThrow()

        val saved = LocalGameRecordJson.decode(encoded)
        assertEquals(listOf(Position(2, 3), variationMove), saved.moves)
        assertEquals(session.current, LocalGameRecord.replay(saved.moves).last())
        assertTrue(session.isInVariation)
        assertTrue(tracker.isSaved(session.currentVariationLine))
    }
}
