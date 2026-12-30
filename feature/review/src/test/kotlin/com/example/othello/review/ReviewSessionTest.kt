package com.example.othello.review

import com.example.othello.game.Disc
import com.example.othello.game.GameState
import com.example.othello.game.MoveOutcome
import com.example.othello.game.Position
import com.example.othello.records.FinishReason
import com.example.othello.records.MatchResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class ReviewSessionTest {
    private val record = ReviewInput(
        id = "record",
        moves = listOf(Position(2, 3), Position(2, 2)),
        result = MatchResult.BLACK_WIN,
        finishedAtEpochMillis = 1,
        finishReason = FinishReason.NORMAL,
    )

    @Test
    fun directReviewStartsBeforePlayersLastPlacementAndCanReturnToStart() {
        val review = ReviewSession(record)
        review.seekBeforeLastMoveBy(Disc.WHITE)
        assertEquals(1, review.cursor)
        assertTrue(record.moves[1] in review.current.legalMoves)
        review.seekBeforeLastMoveBy(Disc.BLACK)
        assertEquals(0, review.cursor)
        val noMoves = ReviewSession(record.copy(moves = emptyList()))
        noMoves.seekBeforeLastMoveBy(Disc.BLACK)
        assertEquals(0, noMoves.cursor)
    }

    @Test
    fun aForcedPassIsNotAReviewDecision() {
        val moves = mutableListOf<Position?>()
        var game = GameState()
        while (game.legalMoves.isNotEmpty()) {
            val move = game.legalMoves.first()
            moves += move
            game = (game.play(move) as MoveOutcome.Played).state
        }
        val player = game.currentPlayer
        val expectedPly = moves.lastIndex - 1
        assertTrue(expectedPly > 0)
        moves += null
        val session = ReviewSession(record.copy(moves = moves))
        session.seekBeforeLastMoveBy(player)
        assertEquals(expectedPly, session.cursor)
        assertEquals(player, session.current.currentPlayer)
        assertTrue(moves[expectedPly] in session.current.legalMoves)
    }

    @Test
    fun navigationAvailabilityTracksInitialMiddleAndFinalPositions() {
        val session = ReviewSession(record)

        assertEquals(
            ReviewNavigationState(
                canGoToFirst = false,
                canGoToPrevious = false,
                canGoToNext = true,
                canGoToLast = true,
            ),
            session.navigationState,
        )
        session.seek(0)
        assertEquals(0, session.cursor)
        session.previous()
        assertEquals(0, session.cursor)

        session.seek(1)
        assertEquals(
            ReviewNavigationState(
                canGoToFirst = true,
                canGoToPrevious = true,
                canGoToNext = true,
                canGoToLast = true,
            ),
            session.navigationState,
        )

        session.seek(session.mainLineLastPly)
        assertEquals(
            ReviewNavigationState(
                canGoToFirst = true,
                canGoToPrevious = true,
                canGoToNext = false,
                canGoToLast = false,
            ),
            session.navigationState,
        )
        session.next()
        assertEquals(session.mainLineLastPly, session.cursor)
        session.seek(session.mainLineLastPly)
        assertEquals(session.mainLineLastPly, session.cursor)
    }

    @Test
    fun mainLineNavigationAndVariationNeverMutateRecord() {
        val session = ReviewSession(record)
        val original = record.copy(moves = record.moves.toList())
        session.seek(1)
        val mainLine = session.current
        session.beginVariation()
        val alternative = mainLine.legalMoves.first { it != record.moves[1] }
        assertTrue(session.playVariation(alternative))
        assertTrue(session.isInVariation)
        assertFalse(session.current == mainLine)

        session.seek(0)
        session.next()
        session.previous()
        assertEquals(1, session.cursor)
        assertEquals(record.moves.take(1) + alternative, session.currentVariationLine)
        session.cancelVariation()
        assertFalse(session.isInVariation)
        assertEquals(mainLine, session.current)
        assertEquals(null, session.currentVariationLine)
        assertEquals(original, record)

        session.seek(0)
        assertEquals(GameState(), session.current)
        session.seek(Int.MAX_VALUE)
        assertEquals(2, session.cursor)
    }

    @Test
    fun currentVariationLineTracksThePersistableContentWithoutEndingEditing() {
        val session = ReviewSession(record)
        session.seek(1)
        session.beginVariation()

        assertEquals(null, session.currentVariationLine)
        assertTrue(session.playVariation(session.current.legalMoves.first()))
        val firstDraft = session.currentVariationLine

        assertTrue(session.isInVariation)
        assertEquals(record.moves.take(1), firstDraft?.take(1))

        assertTrue(session.playVariation(session.current.legalMoves.first()))
        assertTrue(session.isInVariation)
        assertFalse(firstDraft == session.currentVariationLine)
    }

    @Test
    fun variationSaveStateFollowsPersistenceResultsAndContentChanges() = runBlocking {
        val tracker = VariationSaveTracker()
        val initialDraft = listOf(Position(2, 3))
        val editedDraft = initialDraft + Position(2, 2)

        assertFalse(tracker.isSaved(initialDraft))

        val firstSave = tracker.save(initialDraft) { }
        assertTrue(firstSave.isSuccess)
        assertTrue(tracker.isSaved(initialDraft))

        assertFalse(tracker.isSaved(editedDraft))
        val failedSave = tracker.save(editedDraft) { error("persistence failed") }
        assertTrue(failedSave.isFailure)
        assertFalse(tracker.isSaved(editedDraft))

        val secondSave = tracker.save(editedDraft) { }
        assertTrue(secondSave.isSuccess)
        assertTrue(tracker.isSaved(editedDraft))
    }
}
