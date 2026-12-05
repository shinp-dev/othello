package com.example.othello

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.designsystem.OthelloTheme
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PeoplePlayLobbyScreenshotTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun renderLobbyAtConfiguredWidthAndLocale() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val width = checkNotNull(InstrumentationRegistry.getArguments().getString("captureWidth")).toInt()
        val language = InstrumentationRegistry.getArguments().getString("captureLanguage") ?: "ja"
        require(width in setOf(320, 360, 390)) { "Unsupported lobby screenshot width: $width" }
        require(language in setOf("ja", "en")) { "Unsupported lobby screenshot language: $language" }

        val locale = if (language == "ja") Locale.JAPAN else Locale.US
        val configuration = android.content.res.Configuration(context.resources.configuration).apply { setLocale(locale) }
        val localizedContext = context.createConfigurationContext(configuration)
        var created = 0
        val entered = mutableListOf<Int>()
        composeRule.setContent {
            CompositionLocalProvider(LocalContext provides localizedContext, LocalConfiguration provides configuration) {
                OthelloTheme {
                    PeoplePlayLobbyScreen(onBack = {}, lobbyOthers = 2, onCreateRoom = { created += 1 }, onEnterRoom = { entered += it.nameRes })
                }
            }
        }

        composeRule.onNodeWithTag("play_lobby_presence").assertTextEquals(localizedContext.getString(R.string.people_lobby_others, 2))
        val labels = listOf(
            R.string.people_play_title,
            R.string.play_lobby_create_table,
        )
        labels.forEach { id -> composeRule.onNodeWithText(localizedContext.getString(id)).assertIsDisplayed() }
        composeRule.onNodeWithText(localizedContext.getString(R.string.play_lobby_create_table)).assertHasClickAction()

        val rootWidth = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.width
        assertEquals("Compose root width for ${width}dp emulator", width.toFloat(), rootWidth, 1f)
        listOf("play_lobby_title", "play_lobby_supporting").forEach { tag ->
            assertWithinScreen(tag, rootWidth)
        }
        assertWithinScreen("play_lobby_action_${R.string.play_lobby_create_table}", rootWidth)

        val roomList = composeRule.onNodeWithTag("play_lobby_room_list")
        val roomIds = listOf(
            R.string.play_lobby_room_20,
            R.string.play_lobby_room_15,
            R.string.play_lobby_room_10,
            R.string.play_lobby_room_5,
            R.string.play_lobby_room_3,
        )
        val seatedCounts = listOf(1, 2, 1, 1, 2)
        val watcherCounts = listOf(2, 4, 1, 3, 5)
        val playingRooms = setOf(1, 4)

        roomIds.take(3).forEach { roomId ->
            composeRule.onNodeWithTag("play_lobby_room_$roomId").assertIsDisplayed()
        }

        composeRule.waitForIdle()
        instrumentation.waitForIdleSync()
        val renderedRoot = composeRule.onRoot().captureToImage()
        val pixels = renderedRoot.toPixelMap()
        val sampledColors = buildSet {
            for (y in 0 until renderedRoot.height step 8) {
                for (x in 0 until renderedRoot.width step 8) add(pixels[x, y])
            }
        }
        assertTrue("Compose screenshot appears blank at ${width}dp / $language", sampledColors.size > 32)
        assertEquals(PeopleBookPaper, pixels[5, renderedRoot.height / 2])
        val bitmap = renderedRoot.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        assertEquals("Screenshot pixel width for ${width}dp emulator", width, bitmap.width)
        saveScreenshot(context, bitmap, "people-play-lobby-$language-${width}dp.png")
        bitmap.recycle()

        for ((index, roomId) in roomIds.withIndex()) {
            roomList.performScrollToIndex(index)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("play_lobby_room_$roomId").assertIsDisplayed()
            composeRule.onNodeWithTag("play_lobby_room_name_$roomId").assertIsDisplayed()
            composeRule.onNodeWithText(localizedContext.getString(roomId)).assertIsDisplayed()
            composeRule.onNodeWithTag("play_lobby_enter_$roomId").assertHasClickAction().performClick()
            val statusId = if (index in playingRooms) R.string.play_lobby_status_playing else R.string.people_room_waiting
            composeRule.onNodeWithTag("play_lobby_status_$roomId")
                .assertIsDisplayed()
                .assertTextEquals(localizedContext.getString(statusId))
            composeRule.onNodeWithTag("play_lobby_seated_$roomId")
                .assertIsDisplayed()
                .assertTextEquals(localizedContext.getString(R.string.play_lobby_seated, seatedCounts[index]))
            composeRule.onNodeWithTag("play_lobby_watching_$roomId")
                .assertIsDisplayed()
                .assertTextEquals(localizedContext.getString(R.string.play_lobby_watching, watcherCounts[index]))

            repeat(seatedCounts[index]) { participantIndex ->
                composeRule.onNodeWithTag("play_lobby_participant_${roomId}_$participantIndex").assertIsDisplayed()
            }

            assertWithinScreen("play_lobby_status_$roomId", rootWidth)
            assertWithinScreen("play_lobby_room_name_$roomId", rootWidth)
            assertWithinScreen("play_lobby_seated_$roomId", rootWidth)
            assertWithinScreen("play_lobby_watching_$roomId", rootWidth)
        }
        composeRule.onNodeWithText(localizedContext.getString(R.string.play_lobby_create_table)).performClick()
        composeRule.runOnIdle {
            assertEquals(1, created)
            assertEquals(roomIds, entered)
        }
    }

    private fun assertWithinScreen(tag: String, screenWidth: Float) {
        val bounds = composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("$tag extends past the left edge: $bounds", bounds.left >= 0f)
        assertTrue("$tag extends past the right edge: $bounds", bounds.right <= screenWidth)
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
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "Failed to encode lobby screenshot: $name" }
        }
    }
}
