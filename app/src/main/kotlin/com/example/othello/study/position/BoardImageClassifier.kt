package com.example.othello.study.position

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import com.example.othello.game.Board
import com.example.othello.game.Disc
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Local heuristic for an image cropped exactly to the square 8x8 board. */
internal object BoardImageClassifier {
    fun classifyCell(backgroundLuminance: Double, centerLuminance: Double): Disc? {
        val difference = centerLuminance - backgroundLuminance
        // A black disc on the app's dark board differs by only 0.087. Keep the
        // higher noise threshold on lighter boards and for lighter markings.
        val minContrast = if (centerLuminance < 0.15 && difference < 0) 0.06 else 0.14
        if (kotlin.math.abs(difference) < minContrast) return Disc.EMPTY
        return if (difference > 0) Disc.WHITE else Disc.BLACK
    }

    fun classifyLuminances(background: List<Double>, center: List<Double>): Disc? {
        if (background.isEmpty() || center.isEmpty()) return null
        return classifyCell(background.median(), center.median())
    }

    fun classifyBitmap(bitmap: Bitmap): Board? = classifyBoard(bitmap.width, bitmap.height) { x, y ->
        luminance(bitmap.getPixel(x, y))
    }

    internal fun classifyBoard(width: Int, height: Int, brightness: (Int, Int) -> Double): Board? {
        if (width < 64 || height < 64) return null
        val ratio = width.toDouble() / height
        if (kotlin.math.abs(ratio - 1.0) > 0.02) return null
        val rows = (0 until Board.SIZE).map { row ->
            buildString {
                for (column in 0 until Board.SIZE) {
                    val result = sampleCell(width, height, row, column, brightness) ?: return null
                    append(when (result) {
                        Disc.BLACK -> 'B'
                        Disc.WHITE -> 'W'
                        Disc.EMPTY -> '.'
                    })
                }
            }
        }
        return Board.fromRows(rows)
    }

    private fun sampleCell(width: Int, height: Int, row: Int, column: Int, brightness: (Int, Int) -> Double): Disc? {
        val left = column * width / Board.SIZE
        val right = (column + 1) * width / Board.SIZE
        val top = row * height / Board.SIZE
        val bottom = (row + 1) * height / Board.SIZE
        val cellWidth = right - left
        val cellHeight = bottom - top
        val background = ArrayList<Double>()
        val disc = ArrayList<Double>()
        for (dy in 0 until cellHeight) for (dx in 0 until cellWidth) {
            val x = kotlin.math.abs((dx + 0.5) / cellWidth - 0.5)
            val y = kotlin.math.abs((dy + 0.5) / cellHeight - 0.5)
            // Corners outside a full-size disc and a ring outside the legal-move dot.
            when {
                x in 0.35..0.45 && y in 0.35..0.45 -> background += brightness(left + dx, top + dy)
                x * x + y * y in 0.04..0.0784 -> disc += brightness(left + dx, top + dy)
            }
        }
        return classifyLuminances(background, disc)
    }

    private fun luminance(color: Int): Double =
        (0.2126 * Color.red(color) + 0.7152 * Color.green(color) + 0.0722 * Color.blue(color)) / 255.0

    private fun List<Double>.median(): Double {
        val sorted = sorted()
        return sorted[sorted.size / 2]
    }
}

/** Decode a picker URI locally at a bounded size; the source image is never copied or uploaded. */
internal suspend fun readBoardImage(context: android.content.Context, uri: Uri): Board? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsStream = resolver.openInputStream(uri) ?: return null
    boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth < 64 || bounds.outHeight < 64) return null
    if (kotlin.math.abs(bounds.outWidth.toDouble() / bounds.outHeight - 1.0) > 0.02) return null
    currentCoroutineContext().ensureActive()
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 512) sample *= 2
    val bitmap = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return null
    return try {
        currentCoroutineContext().ensureActive()
        BoardImageClassifier.classifyBitmap(bitmap)
    } finally { bitmap.recycle() }
}
