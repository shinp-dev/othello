package com.example.othello.storage

import android.content.Context
import com.example.othello.review.PositionReviewDecodeResult
import com.example.othello.review.PositionReviewRecord
import com.example.othello.review.PositionReviewRecordJson
import com.example.othello.review.PositionReviewStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** App-private persistence dedicated to imported position reviews. */
class JsonFilePositionReviewStore internal constructor(private val file: File) : PositionReviewStore {
    constructor(context: Context) : this(File(context.applicationContext.filesDir, "position-reviews.jsonl"))

    private val mutex = Mutex()

    override suspend fun list(limit: Int): List<PositionReviewRecord> = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (!file.isFile) return@withContext emptyList()
            val decoded = readDecoded()
            if (decoded.hasCorruption) {
                file.replaceJsonLines(PositionReviewRecordJson.encodeList(decoded.records), decoded.corruptLines)
            }
            decoded.records.sortedByDescending { it.updatedAtEpochMillis }.take(limit.coerceAtLeast(0))
        }
    }

    override suspend fun save(record: PositionReviewRecord) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val decoded = readDecoded()
            val next = (decoded.records.filterNot { it.id == record.id } + record)
                .sortedByDescending { it.updatedAtEpochMillis }
            file.replaceJsonLines(PositionReviewRecordJson.encodeList(next), decoded.corruptLines)
        }
    }

    override suspend fun delete(id: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (!file.isFile) return@withContext
            val decoded = readDecoded()
            val remaining = PositionReviewRecordJson.encodeList(decoded.records.filterNot { it.id == id })
            file.replaceJsonLines(remaining, decoded.corruptLines)
        }
    }

    private fun readDecoded(): PositionReviewDecodeResult =
        if (file.isFile) PositionReviewRecordJson.decodeListRecovering(file.readText())
        else PositionReviewDecodeResult(emptyList(), emptyList())
}
