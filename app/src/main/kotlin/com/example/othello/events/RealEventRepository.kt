package com.example.othello.events

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal sealed interface RealEventUiState {
    data class Loaded(val events: List<RealEvent>, val needsUpdate: Boolean = false) : RealEventUiState
    data object Failed : RealEventUiState
}

// Persist only validated fields. Keep the prior file intact if a write fails.
private fun File.saveEvents(events: List<RealEvent>) {
    if (events.isEmpty()) {
        Files.deleteIfExists(toPath())
        return
    }
    val data = JsonArray(events.map { event ->
        buildJsonObject {
            put("prefectureCode", event.prefectureCode)
            put("prefectureName", event.prefectureName)
            put("date", event.date)
            put("eventName", event.eventName)
            put("venueName", event.venueName)
            put("sourceUrl", event.sourceUrl)
            put("retrievedDate", event.retrievedDate)
            if (event.endDate != event.date) put("endDate", event.endDate)
            if (event.displayUntil != event.endDate) put("displayUntil", event.displayUntil)
        }
    }).toString()
    val temporary = File.createTempFile("events", ".tmp", parentFile)
    try {
        temporary.writeText(data)
        Files.move(temporary.toPath(), toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } finally {
        temporary.delete()
    }
}

// Never include exception messages, URLs or response bodies in diagnostics.
internal enum class RealEventIssue { INVALID_FEED, FETCH_FAILED, CACHE_READ_FAILED, CACHE_WRITE_FAILED }

internal fun RealEventUiState.forEventDay(today: LocalDate): RealEventUiState {
    if (this !is RealEventUiState.Loaded) return this
    val current = events.filter { it.isListed(today) }.distinct()
    return if (needsUpdate && current.isEmpty()) RealEventUiState.Failed else copy(events = current)
}

internal suspend fun loadRealEvents(
    fetcher: RealEventFetcher,
    cache: File,
    clock: Clock = Clock.systemUTC(),
    report: (RealEventIssue) -> Unit = {},
): RealEventUiState = withContext(Dispatchers.IO) {
    val fresh = try {
        fetcher.fetch()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        report(if (failure is RealEventFormatException) RealEventIssue.INVALID_FEED else RealEventIssue.FETCH_FAILED)
        null
    }
    val today = LocalDate.now(clock.withZone(eventZone))
    if (fresh != null) {
        val current = fresh.filter { it.isListed(today) }.distinct()
        try {
            cache.saveEvents(current)
        } catch (_: IOException) {
            report(RealEventIssue.CACHE_WRITE_FAILED)
            return@withContext RealEventUiState.Loaded(current, needsUpdate = true)
        }
        return@withContext RealEventUiState.Loaded(current)
    }
    if (!cache.isFile) return@withContext RealEventUiState.Failed
    try {
        val events = decodeRealEvents(cache.inputStream().use(InputStream::readBoundedRealEventsBody))
        RealEventUiState.Loaded(events, needsUpdate = true).forEventDay(today)
    } catch (_: Exception) {
        report(RealEventIssue.CACHE_READ_FAILED)
        RealEventUiState.Failed
    }
}
