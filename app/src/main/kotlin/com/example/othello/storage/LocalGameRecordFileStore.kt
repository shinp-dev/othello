package com.example.othello.storage

import android.content.Context
import com.example.othello.records.LocalGameRecord
import com.example.othello.records.LocalGameRecordDecodeResult
import com.example.othello.records.LocalGameRecordJson
import com.example.othello.records.LocalGameRecordReadResult
import com.example.othello.records.LocalGameRecordStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** App-private, server-independent persistence for LocalGameRecord. */
class JsonFileLocalGameRecordStore internal constructor(private val file: File) : LocalGameRecordStore {
    constructor(context: Context) : this(File(context.applicationContext.filesDir, "local-game-records.jsonl"))

    private val mutex = Mutex()

    override suspend fun list(limit: Int): List<LocalGameRecord> = listResult(limit).records

    override suspend fun listResult(limit: Int): LocalGameRecordReadResult = mutex.withLock {
        withContext(Dispatchers.IO) { listResultLocked(limit) }
    }

    override suspend fun save(record: LocalGameRecord) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val decoded = readDecoded()
            val next = (decoded.records.filterNot { it.localId == record.localId } + record)
                .sortedByDescending { it.createdAtEpochMillis }
            file.replaceJsonLines(LocalGameRecordJson.encodeList(next), decoded.corruptLines)
        }
    }

    override suspend fun delete(localId: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (!file.isFile) return@withContext
            val decoded = readDecoded()
            val remaining = LocalGameRecordJson.encodeList(decoded.records.filterNot { it.localId == localId })
            file.replaceJsonLines(remaining, decoded.corruptLines)
        }
    }

    private fun listResultLocked(limit: Int): LocalGameRecordReadResult {
        if (!file.isFile) return LocalGameRecordReadResult(emptyList())
        val decoded = readDecoded()
        val recovered = if (decoded.hasCorruption) {
            runCatching {
                file.replaceJsonLines(LocalGameRecordJson.encodeList(decoded.records), decoded.corruptLines)
            }.isSuccess
        } else {
            false
        }
        return LocalGameRecordReadResult(
            records = decoded.records.sortedByDescending { it.createdAtEpochMillis }.take(limit.coerceAtLeast(0)),
            corruptLineCount = decoded.corruptLines.size,
            recoveryCompleted = recovered,
        )
    }

    private fun readDecoded(): LocalGameRecordDecodeResult =
        if (file.isFile) LocalGameRecordJson.decodeListRecovering(file.readText())
        else LocalGameRecordDecodeResult(emptyList(), emptyList())
}
