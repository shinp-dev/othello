package com.example.othello.review

import com.example.othello.game.Board
import com.example.othello.game.Disc
import com.example.othello.game.Position
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class PositionReviewRecord(
    val id: String,
    val title: String,
    val initialBoard: Board,
    val initialSideToMove: Disc,
    val moves: List<Position>,
    val cursor: Int,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
) {
    init {
        require(id.isNotBlank())
        require(title.isNotBlank())
        require(initialSideToMove != Disc.EMPTY)
        require(moves.size <= Board.SIZE * Board.SIZE)
        require(cursor in 0..moves.size)
        require(createdAtEpochMillis >= 0)
        require(updatedAtEpochMillis >= createdAtEpochMillis)
    }
}

@Serializable
private data class PositionReviewRecordDto(
    val id: String,
    val title: String,
    @SerialName("initial_board") val initialBoard: String,
    @SerialName("initial_side_to_move") val initialSideToMove: String,
    val moves: List<String>,
    val cursor: Int,
    @SerialName("created_at") val createdAtEpochMillis: Long,
    @SerialName("updated_at") val updatedAtEpochMillis: Long,
)

data class PositionReviewDecodeResult(
    val records: List<PositionReviewRecord>,
    val corruptLines: List<String>,
) {
    val hasCorruption: Boolean get() = corruptLines.isNotEmpty()
}

object PositionReviewRecordJson {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false }

    fun encode(record: PositionReviewRecord): String = json.encodeToString(
        PositionReviewRecordDto(
            id = record.id,
            title = record.title,
            initialBoard = record.initialBoard.toCompactString(),
            initialSideToMove = record.initialSideToMove.name,
            moves = record.moves.map(::positionToCoordinate),
            cursor = record.cursor,
            createdAtEpochMillis = record.createdAtEpochMillis,
            updatedAtEpochMillis = record.updatedAtEpochMillis,
        ),
    )

    fun decode(encoded: String): PositionReviewRecord {
        val dto = json.decodeFromString<PositionReviewRecordDto>(encoded)
        val record = PositionReviewRecord(
            id = dto.id,
            title = dto.title,
            initialBoard = boardFromCompactString(dto.initialBoard),
            initialSideToMove = Disc.valueOf(dto.initialSideToMove),
            moves = dto.moves.map { coordinate ->
                require(coordinatePattern.matches(coordinate)) { "invalid saved coordinate" }
                coordinateToPosition(coordinate)
            },
            cursor = dto.cursor,
            createdAtEpochMillis = dto.createdAtEpochMillis,
            updatedAtEpochMillis = dto.updatedAtEpochMillis,
        )
        PositionReviewSession(record)
        return record
    }

    fun encodeList(records: List<PositionReviewRecord>): String = records.joinToString("\n", transform = ::encode)

    fun decodeListRecovering(encoded: String): PositionReviewDecodeResult {
        val records = mutableListOf<PositionReviewRecord>()
        val corruptLines = mutableListOf<String>()
        encoded.lineSequence().filter { it.isNotBlank() }.forEach { line ->
            runCatching { decode(line) }
                .onSuccess(records::add)
                .onFailure { corruptLines += line }
        }
        return PositionReviewDecodeResult(records, corruptLines)
    }
}

interface PositionReviewStore {
    suspend fun list(limit: Int = 50): List<PositionReviewRecord>
    suspend fun save(record: PositionReviewRecord)
    suspend fun delete(id: String)
}

private fun positionToCoordinate(position: Position): String =
    "${('a'.code + position.column).toChar()}${position.row + 1}"

private fun boardFromCompactString(encoded: String): Board {
    require(encoded.length == Board.SIZE * Board.SIZE) { "invalid saved board length" }
    return Board.fromRows(
        encoded.chunked(Board.SIZE).map { row ->
            row.map { cell ->
                when (cell) {
                    '0' -> '.'
                    '1' -> 'B'
                    '2' -> 'W'
                    else -> error("invalid saved board cell")
                }
            }.joinToString("")
        },
    )
}
