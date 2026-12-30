package com.example.othello

import android.content.ContentValues
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.designsystem.OthelloTheme
import com.example.othello.home.HomeScreen
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Captures the real Compose layout on the emulator, including system bars. */
class HomeScreenshotTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun captureJapaneseHome() = captureHome("ja", Locale.JAPAN)

    @Test fun captureEnglishHome() = captureHome("en", Locale.US)

    private fun captureHome(language: String, locale: Locale) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        val localizedContext = context.createConfigurationContext(configuration)
        val width = checkNotNull(InstrumentationRegistry.getArguments().getString("captureWidth"))
        val choices = listOf(
            localizedContext.getString(R.string.enjoy_casually_accessibility),
            localizedContext.getString(R.string.enjoy_together_accessibility),
            localizedContext.getString(R.string.enjoy_deeply_accessibility),
        )
        val selectedModes = mutableListOf<Chapter>()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides configuration,
            ) {
                OthelloTheme {
                    HomeScreen(
                        onSelect = { selectedModes += it },
                    )
                }
            }
        }
        choices.forEach {
            composeRule.onNodeWithContentDescription(it).assertHasClickAction().assertIsDisplayed()
        }
        composeRule.waitForIdle()
        saveScreenshot("home-$language-${width}dp.png")
        // Tap the photo itself, not the heading or chevron: the whole chapter is a button.
        listOf("casual", "people", "deep").forEach { chapter ->
            composeRule.onNodeWithTag("home-chapter-$chapter-photo", useUnmergedTree = true)
                .assertIsDisplayed().performTouchInput { click(center) }
        }
        composeRule.runOnIdle {
            assertEquals(listOf(Chapter.CASUAL, Chapter.EVENTS, Chapter.STUDY), selectedModes)
        }
    }

    private fun saveScreenshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        var bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        // Compose semantics may be ready a frame before the emulator display buffer updates.
        val paper = android.graphics.Color.rgb(247, 243, 234)
        for (attempt in 0 until 20) {
            if (bitmap.getPixel(5, bitmap.height / 2) == paper) break
            bitmap.recycle()
            Thread.sleep(100)
            bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        }
        assertEquals("Emulator screenshot did not render the paper margin", paper, bitmap.getPixel(5, bitmap.height / 2))
        val context = instrumentation.targetContext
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
        bitmap.recycle()
    }
}
