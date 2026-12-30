package com.example.othello.analysis.edax

import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import org.apache.commons.compress.archivers.sevenz.SevenZFile

/** Deliberately separate engine and evaluation-data versions. The archive URL is pinned below. */
object EdaxReleaseConstants {
    internal const val MAX_EVALUATION_BYTES = 13_952_436L
    const val ENGINE_VERSION = "4.6"
    const val EVALUATION_DATA_VERSION = "4.4"
    const val OFFICIAL_EVALUATION_ARCHIVE_URL =
        "https://github.com/abulmo/edax-reversi/releases/download/v4.4/eval.7z"
}

internal object OfficialEvalDownloader {
    private const val MAX_ARCHIVE_BYTES = 64L * 1024L * 1024L

    fun download(destination: File) {
        val connection = (URL(EdaxReleaseConstants.OFFICIAL_EVALUATION_ARCHIVE_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "Chanriva-EdaxData/1.0")
        }
        try {
            require(connection.url.protocol == "https") { "公式評価データの接続先が安全ではありません" }
            val responseCode = connection.responseCode
            require(responseCode in 200..299) { "公式評価データを取得できませんでした（HTTP $responseCode）" }
            val contentLength = connection.contentLengthLong
            require(contentLength <= MAX_ARCHIVE_BYTES || contentLength < 0L) { "公式評価データが大きすぎます" }
            requireNotNull(connection.inputStream).use { input ->
                FileOutputStream(destination).buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var copied = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        require(copied <= MAX_ARCHIVE_BYTES) { "公式評価データが大きすぎます" }
                        output.write(buffer, 0, count)
                    }
                    require(copied > 0L) { "公式評価データが空です" }
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}

/** Extracts one eval.dat entry without materialising any other archive entry. */
internal object EdaxEvalArchiveExtractor {
    fun extract(archive: File, destination: File, maximumBytes: Long) {
        var found = false
        try {
            SevenZFile.builder().setFile(archive).get().use { sevenZ ->
                while (true) {
                    val entry = sevenZ.nextEntry ?: break
                    if (entry.isDirectory || entry.name.fileName() != "eval.dat") continue
                    require(!found) { "7z内にeval.datが複数あります" }
                    require(entry.size < 0L || entry.size <= maximumBytes) { "展開後の評価データが大きすぎます" }
                    destination.outputStream().buffered().use { output ->
                        var copied = 0L
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val count = sevenZ.read(buffer)
                            if (count < 0) break
                            copied += count
                            require(copied <= maximumBytes) { "展開後の評価データが大きすぎます" }
                            output.write(buffer, 0, count)
                        }
                        require(copied > 0L) { "eval.datが空です" }
                        require(entry.size < 0L || copied == entry.size) { "eval.datの展開サイズが不正です" }
                    }
                    found = true
                }
            }
            require(found) { "7z内にeval.datがありません" }
        } catch (failure: Throwable) {
            destination.delete()
            throw failure
        }
    }

    private fun String.fileName(): String = replace('\\', '/').substringAfterLast('/')
}
