package com.example.othello.records

import com.example.othello.game.CanonicalMoves
import com.example.othello.game.Disc
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class LocalGameRecordDto(
    @SerialName("local_id") val localId: String,
    val moves: String,
    @SerialName("created_at") val createdAtEpochMillis: Long,
    val type: String,
    val result: String? = null,
    @SerialName("finish_reason") val finishReason: String? = null,
    @SerialName("player_disc") val playerDisc: String? = null,
    @SerialName("source_match_id") val sourceMatchId: String? = null,
    val memo: String? = null,
    @SerialName("people_play") val peoplePlay: PeoplePlayLocalMetadata? = null,
    // Older readers reject unknown keys. Keep unnamed records in their original format.
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("ai_opponent_name") val aiOpponentName: String? = null,
)

/** Stable, dependency-free-on-Android representation for the private local store. */
object LocalGameRecordJson {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false }

    fun encode(record: LocalGameRecord): String = json.encodeToString(
        LocalGameRecordDto(
            localId = record.localId,
            moves = record.canonicalMoves,
            createdAtEpochMillis = record.createdAtEpochMillis,
            type = record.type.name,
            result = record.result?.name,
            finishReason = record.finishReason?.name,
            playerDisc = record.playerDisc?.name,
            sourceMatchId = record.sourceMatchId,
            memo = record.memo,
            peoplePlay = record.peoplePlay,
            aiOpponentName = record.aiOpponentName,
        ),
    )

    fun decode(encoded: String): LocalGameRecord {
        val dto = json.decodeFromString<LocalGameRecordDto>(encoded)
        return LocalGameRecord(
            localId = dto.localId,
            moves = CanonicalMoves.decode(dto.moves),
            createdAtEpochMillis = dto.createdAtEpochMillis,
            type = LocalRecordType.valueOf(dto.type),
            result = dto.result?.let(MatchResult::valueOf),
            finishReason = dto.finishReason?.let(FinishReason::valueOf),
            playerDisc = dto.playerDisc?.let(Disc::valueOf),
            sourceMatchId = dto.sourceMatchId,
            memo = dto.memo,
            peoplePlay = dto.peoplePlay,
            aiOpponentName = dto.aiOpponentName,
        )
    }

    fun encodeList(records: List<LocalGameRecord>): String = records.joinToString("\n", transform = ::encode)

    fun decodeListRecovering(encoded: String): LocalGameRecordDecodeResult {
        val records = mutableListOf<LocalGameRecord>()
        val corruptLines = mutableListOf<String>()
        encoded.lineSequence()
            .filter { it.isNotBlank() }
            .forEach { line ->
                runCatching { decode(line) }
                    .onSuccess(records::add)
                    .onFailure { corruptLines += line }
            }
        return LocalGameRecordDecodeResult(records, corruptLines)
    }
}

/** Preserve unreadable lines separately so valid records can still be loaded. */
data class LocalGameRecordDecodeResult(
    val records: List<LocalGameRecord>,
    val corruptLines: List<String>,
) {
    val hasCorruption: Boolean get() = corruptLines.isNotEmpty()
}
