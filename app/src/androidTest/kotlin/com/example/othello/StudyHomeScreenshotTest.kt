package com.example.othello

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.designsystem.OthelloTheme
import com.example.othello.study.StudyHomeScreen
import com.example.othello.ui.PageBackground
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StudyHomeScreenshotTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun renderStudyHomeAtConfiguredWidth() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val configuration = android.content.res.Configuration(context.resources.configuration).apply {
            setLocale(Locale.JAPAN)
        }
        val localizedContext = context.createConfigurationContext(configuration)
        val width = checkNotNull(InstrumentationRegistry.getArguments().getString("captureWidth")).toInt()
        require(width in setOf(320, 360, 390)) { "Unsupported Study screenshot width: $width" }

        var backClicks = 0
        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides configuration,
            ) {
                OthelloTheme {
                    StudyHomeScreen(
                        onBack = { backClicks++ },
                        failedLocalRecordSaveCount = 0,
                        onRetryFailedLocalRecords = {},
                        onLocalHumanStart = {},
                        onPositionReview = {},
                        onTheoryExploration = {},
                        onGameRecords = {},
                        onMatchSettings = {},
                        onReviewSettings = {},
                        onCommonSettings = {},
                        onMore = {},
                    )
                }
            }
        }

        listOf(
            R.string.study_home_title,
            R.string.two_player_match,
            R.string.game_records,
            R.string.position_review,
            R.string.theory_exploration,
        ).forEach { id ->
            composeRule.onNodeWithText(localizedContext.getString(id)).assertIsDisplayed()
        }
        composeRule.onNodeWithText(localizedContext.getString(R.string.two_player_match)).assertHasClickAction()

        composeRule.waitForIdle()
        val bitmap = awaitVisibleStudyHomeScreen()
        assertEquals("Screenshot pixel width for ${width}dp emulator", width, bitmap.width)
        saveScreenshot(context, bitmap, "study-home-${width}dp.png")
        bitmap.recycle()
        listOf("オンライン対戦", "オンライン棋譜", "Researchへの参加").forEach { label ->
            composeRule.onNodeWithText(label).assertDoesNotExist()
        }
        listOf(
            R.string.game_records,
            R.string.position_review,
            R.string.theory_exploration,
            R.string.match_settings,
            R.string.review_settings,
            R.string.common_settings,
            R.string.more,
        ).forEach { id ->
            composeRule.onNodeWithText(localizedContext.getString(id))
                .performScrollTo().assertIsDisplayed().assertHasClickAction()
        }
        composeRule.onNodeWithText("‹  ${localizedContext.getString(R.string.back)}")
            .performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, backClicks) }
    }

    private fun awaitVisibleStudyHomeScreen(): Bitmap {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val deadline = SystemClock.uptimeMillis() + 12_000L
        do {
            composeRule.waitForIdle()
            val frame = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
            // Sample the left margin, where no row, glyph or separator is drawn.
            if (frame.getPixel(frame.width / 40, frame.height / 2) == PageBackground.toArgb()) return frame
            frame.recycle()
            Thread.sleep(250)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError("StudyHomeScreen background was not visible before capture")
    }

    private fun saveScreenshot(context: android.content.Context, bitmap: Bitmap, name: String) {
        val uri = checkNotNull(context.contentResolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ChanrivaPreviews")
            },
        ))
        checkNotNull(context.contentResolver.openOutputStream(uri)).use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        }
    }
}
