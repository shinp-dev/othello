package com.example.othello.records

data class LocalGameRecordReadResult(
    val records: List<LocalGameRecord>,
    val corruptLineCount: Int = 0,
    val recoveryCompleted: Boolean = false,
)

interface LocalGameRecordStore {
    suspend fun list(limit: Int = 50): List<LocalGameRecord>
    suspend fun listResult(limit: Int = 50): LocalGameRecordReadResult =
        LocalGameRecordReadResult(list(limit))
    suspend fun save(record: LocalGameRecord)
    suspend fun delete(localId: String)

    suspend fun updateMemo(localId: String, memo: String?) {
        val record = list(Int.MAX_VALUE).firstOrNull { it.localId == localId }
            ?: error("local record not found: $localId")
        save(record.copy(memo = memo?.trim()?.takeIf { it.isNotEmpty() }))
    }
}
