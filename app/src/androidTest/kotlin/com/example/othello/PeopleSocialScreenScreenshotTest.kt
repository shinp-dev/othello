package com.example.othello

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.designsystem.OthelloTheme
import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Captures the production PeopleSocialScreen with no mock participation or notification affordance. */
class PeopleSocialScreenScreenshotTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun renderPeopleSocialAtConfiguredWidth() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val configuration = android.content.res.Configuration(context.resources.configuration).apply {
            setLocale(Locale.JAPAN)
        }
        val localizedContext = context.createConfigurationContext(configuration)
        val width = checkNotNull(InstrumentationRegistry.getArguments().getString("captureWidth")).toInt()
        require(width in setOf(320, 360, 390)) { "Unsupported PeopleSocial screenshot width: $width" }

        var returned = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides configuration,
            ) {
                OthelloTheme {
                    PeopleSocialScreen(onBack = { returned = true })
                }
            }
        }

        composeRule.onNodeWithText(localizedContext.getString(R.string.people_social_title)).assertIsDisplayed()
        composeRule.onNodeWithText(localizedContext.getString(R.string.people_social_prompt)).assertIsDisplayed()
        composeRule.onNodeWithText(localizedContext.getString(R.string.people_social_supporting)).assertIsDisplayed()
        composeRule.onNodeWithText(localizedContext.getString(R.string.people_social_unavailable)).assertIsDisplayed()
        (listOf("19:00", "19:30", "20:00", "20:30", "21:00", "21:30", "22:00", "タップで選択", "通知します") + (1..7).map { "${it}人" }).forEach {
            composeRule.onNodeWithText(it, substring = true).assertDoesNotExist()
        }
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(1)
        composeRule.waitForIdle()
        val bitmap = awaitVisibleSocialScreen()
        assertEquals("Screenshot pixel width for ${width}dp emulator", width, bitmap.width)
        saveScreenshot(context, bitmap, "people-social-${width}dp.png")
        bitmap.recycle()
        composeRule.onNodeWithText(localizedContext.getString(R.string.back), substring = true).performClick()
        composeRule.runOnIdle { assertTrue(returned) }
        println("Rendered PeopleSocialScreen at ${width}dp: people-social-${width}dp.png")
    }

    private fun awaitVisibleSocialScreen(): Bitmap {
        val frame = composeRule.onRoot().captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        assertEquals("People Book paper background", android.graphics.Color.rgb(247, 243, 234), frame.getPixel(5, frame.height / 2))
        return frame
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
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                "Failed to encode PeopleSocial screenshot: $name"
            }
        }
    }
}
