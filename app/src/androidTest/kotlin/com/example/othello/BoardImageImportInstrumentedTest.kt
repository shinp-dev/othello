package com.example.othello

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.example.othello.game.Board
import com.example.othello.game.Disc
import com.example.othello.game.Position
import com.example.othello.study.position.readBoardImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoardImageImportInstrumentedTest {
    @Test fun fileUriOddWidthBoardDecodesBlackWhiteAndEmptySquares() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "board-image-odd.png")
        try {
            writeBoardImage(file, 401, 399)
            val decoded = withContext(Dispatchers.IO) { readBoardImage(context, Uri.fromFile(file)) }
            assertEquals(Board.initial(), decoded)
            assertEquals(Disc.BLACK, decoded!![Position(3, 4)])
            assertEquals(Disc.WHITE, decoded[Position(3, 3)])
            assertEquals(Disc.EMPTY, decoded[Position(0, 0)])
        } finally { file.delete() }
    }

    @Test fun largeImageIsSampledAndInvalidInputsAreRejected() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val large = File(context.cacheDir, "board-image-large.png")
        val small = File(context.cacheDir, "board-image-small.png")
        val nonSquare = File(context.cacheDir, "board-image-nonsquare.png")
        val invalid = File(context.cacheDir, "board-image-invalid.txt")
        try {
            writeBoardImage(large, 1025, 1023)
            assertEquals(Board.initial(), withContext(Dispatchers.IO) { readBoardImage(context, Uri.fromFile(large)) })
            writeBlankImage(small, 32, 32)
            writeBlankImage(nonSquare, 400, 200)
            invalid.writeText("not an image")
            assertNull(withContext(Dispatchers.IO) { readBoardImage(context, Uri.fromFile(small)) })
            assertNull(withContext(Dispatchers.IO) { readBoardImage(context, Uri.fromFile(nonSquare)) })
            assertNull(withContext(Dispatchers.IO) { readBoardImage(context, Uri.fromFile(invalid)) })
        } finally {
            large.delete(); small.delete(); nonSquare.delete(); invalid.delete()
        }
    }

    private fun writeBoardImage(file: File, width: Int, height: Int) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.rgb(39, 132, 73))
            val scaleX = width / 8f
            val scaleY = height / 8f
            val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 90, 49); strokeWidth = 1f }
            for (i in 0..8) {
                canvas.drawLine(i * scaleX, 0f, i * scaleX, height.toFloat(), grid)
                canvas.drawLine(0f, i * scaleY, width.toFloat(), i * scaleY, grid)
            }
            val disc = Paint(Paint.ANTI_ALIAS_FLAG)
            Board.initial().positionsOf(Disc.BLACK).forEach { position ->
                disc.color = Color.BLACK
                canvas.drawCircle((position.column + 0.5f) * scaleX, (position.row + 0.5f) * scaleY, minOf(scaleX, scaleY) * 0.34f, disc)
            }
            Board.initial().positionsOf(Disc.WHITE).forEach { position ->
                disc.color = Color.WHITE
                canvas.drawCircle((position.column + 0.5f) * scaleX, (position.row + 0.5f) * scaleY, minOf(scaleX, scaleY) * 0.34f, disc)
            }
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally { bitmap.recycle() }
    }

    private fun writeBlankImage(file: File, width: Int, height: Int) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try { file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

}
