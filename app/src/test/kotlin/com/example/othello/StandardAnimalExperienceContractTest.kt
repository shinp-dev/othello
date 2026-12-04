package com.example.othello

import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class StandardAnimalExperienceContractTest {
    private fun source(name: String) = File("src/main/kotlin/com/example/othello/$name.kt").readText()

    @Test
    fun animalPackUsesItsOwnPhotoGalleryWithoutChangingMatchProgress() {
        val route = source("StandardAiScreens")
        val gallery = source("StandardAnimalGallery")
        assertTrue("StandardAnimalGallery(" in route)
        assertTrue("val activePlayer = activePlayerId?.let(pack::player)?.takeIf(progress::isUnlocked)" in route)
        assertTrue("pack.players.getOrNull(animalIndex - 1)" in gallery)
        assertTrue("pack.players.getOrNull(animalIndex + 1)" in gallery)
        assertTrue("rememberSaveable(current.id)" in gallery)
        assertTrue("Button(onClick = onStart, enabled = unlocked" in gallery)
    }

    @Test
    fun companionIsClippedAndIndependentOfMovesAndAnimatesOnlyInTheForeground() {
        val companion = source("StandardAnimalCompanion")
        assertTrue(".clipToBounds()" in companion)
        assertTrue("Lifecycle.State.RESUMED" in companion)
        assertTrue("MotionDurationScale" in companion)
        assertTrue("Random.nextLong" in companion)
        assertFalse("viewState" in companion)
        assertFalse("currentPlayer" in companion)
        assertFalse("moveCount" in companion)
    }
}
