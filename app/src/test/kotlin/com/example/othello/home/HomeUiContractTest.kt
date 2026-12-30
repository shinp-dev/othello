package com.example.othello.home

import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class HomeUiContractTest {
    private val screen = File("src/main/kotlin/com/example/othello/home/HomeScreen.kt").readText()

    @Test
    fun choicesHavePurposeLedLabelsAndSeparateRectangularActions() {
        assertTrue("R.string.enjoy_casually" in screen)
        assertTrue("R.string.enjoy_together" in screen)
        assertTrue("R.string.enjoy_deeply" in screen)
        assertTrue("onSelect(Chapter.EVENTS)" in screen)
        assertTrue(".clickable(role = Role.Button" in screen)
        assertTrue("verticalScroll(rememberScrollState())" in screen)
        assertTrue("R.drawable.home_chapter_casual" in screen)
        assertTrue("R.drawable.home_chapter_people" in screen)
        assertTrue("R.drawable.home_chapter_deep" in screen)
        assertTrue("heightIn(min = 48.dp)" in screen)
        assertTrue("contentScale = ContentScale.Crop" in screen)
        assertFalse("R.string.casual_mode" in screen)
        assertFalse("R.string.advanced_mode" in screen)
    }

    @Test
    fun previewCoversBothRequestedWidths() {
        assertTrue("widthDp = 360" in screen)
        assertTrue("widthDp = 390" in screen)
    }
}
