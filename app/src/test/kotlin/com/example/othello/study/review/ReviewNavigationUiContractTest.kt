package com.example.othello.study.review

import java.io.File
import kotlin.test.assertEquals
import org.junit.Test

class ReviewNavigationUiContractTest {
    private val gameReviewScreens = File("src/main/kotlin/com/example/othello/study/review/GameReviewScreen.kt").readText()

    @Test
    fun localReviewBindsEveryNavigationButtonToSessionState() {
        assertEquals(1, gameReviewScreens.countOccurrences("firstEnabled = navigation.canGoToFirst"))
        assertEquals(1, gameReviewScreens.countOccurrences("canGoBack = navigation.canGoToPrevious"))
        assertEquals(1, gameReviewScreens.countOccurrences("canGoForward = navigation.canGoToNext"))
        assertEquals(1, gameReviewScreens.countOccurrences("lastEnabled = navigation.canGoToLast"))
    }

    private fun String.countOccurrences(value: String): Int =
        windowed(value.length).count { it == value }
}
