package com.example.othello

import java.io.File
import kotlin.test.assertTrue
import org.junit.Test

class StatusBarStyleContractTest {
    private val mainActivity = File("src/main/kotlin/com/example/othello/MainActivity.kt").readText()
    private val styles = File("src/main/res/values/styles.xml").readText()

    @Test
    fun statusBarInsetUsesTheAppBackgroundBehindHome() {
        val setContent = mainActivity.substringAfter("setContent {")

        assertTrue("windowInsetsTopHeight(WindowInsets.statusBars)" in setContent)
        assertTrue("background(MaterialTheme.colorScheme.background)" in setContent)
        assertTrue(setContent.indexOf("windowInsetsTopHeight") < setContent.indexOf("HomeRoute("))
    }

    @Test
    fun studyMenuAndWorkspaceClearStatusAndNavigationBars() {
        val studyHome = File("src/main/kotlin/com/example/othello/study/StudyHomeScreen.kt").readText()
        assertTrue(".windowInsetsPadding(WindowInsets.safeDrawing)" in studyHome)
        val workspace = File("src/main/kotlin/com/example/othello/study/StudyRoute.kt").readText()
        assertTrue("Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing))" in workspace)
    }

    @Test
    fun statusIconsStayLightAndNavigationBarStyleIsUnchanged() {
        assertTrue("<item name=\"android:statusBarColor\">@color/chanriva_background</item>" in styles)
        assertTrue("<item name=\"android:windowLightStatusBar\">false</item>" in styles)
        assertTrue("<item name=\"android:navigationBarColor\">@color/chanriva_surface_elevated</item>" in styles)
    }
}
