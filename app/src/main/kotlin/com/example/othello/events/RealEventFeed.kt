package com.example.othello.events

import androidx.compose.foundation.layout.size
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal const val REAL_EVENTS_URL =
    "https://raw.githubusercontent.com/shinp-dev/chanriva-events/main/events.json"

internal val eventZone = ZoneId.of("Asia/Tokyo")
private const val REAL_EVENTS_TIMEOUT_MILLIS = 10_000
private const val MAX_REAL_EVENTS_BYTES = 256 * 1024
private const val MAX_REAL_EVENT_COUNT = 500
private const val MAX_REAL_EVENT_TEXT_LENGTH = 160
private const val MAX_REAL_EVENT_URL_LENGTH = 2_048

internal data class RealEvent(
    val prefectureCode: String,
    val prefectureName: String,
    val date: String,
    val eventName: String,
    val venueName: String,
    val sourceUrl: String,
    val retrievedDate: String,
    val endDate: String = date,
    val displayUntil: String = endDate,
) {
    fun isListed(today: LocalDate) = today.toString() <= minOf(endDate, displayUntil)
}

internal data class RealEventHttpResponse(
    val statusCode: Int,
    val body: String,
)

internal fun interface RealEventHttpTransport {
    suspend fun get(url: String): RealEventHttpResponse
}

internal fun interface RealEventFetcher {
    suspend fun fetch(): List<RealEvent>
}

internal class GitHubRealEventFetcher(
    private val transport: RealEventHttpTransport = UrlConnectionRealEventHttpTransport(),
    private val endpoint: String = REAL_EVENTS_URL,
) : RealEventFetcher {
    override suspend fun fetch(): List<RealEvent> {
        val response = transport.get(endpoint)
        if (response.statusCode !in 200..299) throw RealEventFetchException()
        return decodeRealEvents(response.body)
    }
}

internal class UrlConnectionRealEventHttpTransport(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : RealEventHttpTransport {
    override suspend fun get(url: String): RealEventHttpResponse = withContext(dispatcher) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = true
            connection.connectTimeout = REAL_EVENTS_TIMEOUT_MILLIS
            connection.readTimeout = REAL_EVENTS_TIMEOUT_MILLIS
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Cache-Control", "no-cache")
            val statusCode = connection.responseCode
            RealEventHttpResponse(
                statusCode = statusCode,
                body = if (statusCode in 200..299) {
                    connection.inputStream.use(InputStream::readBoundedRealEventsBody)
                } else {
                    ""
                },
            )
        } finally {
            connection.disconnect()
        }
    }
}

internal fun decodeRealEvents(encoded: String): List<RealEvent> {
    if (encoded.toByteArray().size > MAX_REAL_EVENTS_BYTES) throw RealEventFormatException()
    val array = try {
        Json.parseToJsonElement(encoded) as? JsonArray
    } catch (_: Exception) {
        null
    } ?: throw RealEventFormatException()

    if (array.size > MAX_REAL_EVENT_COUNT) throw RealEventFormatException()

    // A broken item is not grounds for hiding unrelated events. Only [] is a valid empty feed.
    val decoded = array.mapNotNull { element ->
        val event = element as? JsonObject ?: return@mapNotNull null
        try {
            decodeRealEvent(event)
        } catch (_: RealEventFormatException) {
            null
        }
    }
    if (array.isNotEmpty() && decoded.isEmpty()) throw RealEventFormatException()
    return decoded.sortedWith(
        compareBy<RealEvent>(
            { it.prefectureCode },
            { it.date },
            { it.eventName },
        ),
    )
}

private fun decodeRealEvent(event: JsonObject): RealEvent {
    val prefectureCode = event.requiredString("prefectureCode", 2)
    val prefectureName = event.requiredString("prefectureName", MAX_REAL_EVENT_TEXT_LENGTH)
    val date = event.requiredString("date", 10)
    val endDate = if ("endDate" in event) event.requiredString("endDate", 10) else date
    val displayUntil = if ("displayUntil" in event) event.requiredString("displayUntil", 10) else endDate
    if (!endDate.isIsoDate() || !displayUntil.isIsoDate() || endDate < date) throw RealEventFormatException()
    val eventName = event.requiredString("eventName", MAX_REAL_EVENT_TEXT_LENGTH)
    val venueName = event.requiredString("venueName", MAX_REAL_EVENT_TEXT_LENGTH)
    val sourceUrl = event.requiredString("sourceUrl", MAX_REAL_EVENT_URL_LENGTH)
    val retrievedDate = event.requiredString("retrievedDate", 10)

    val prefectureNumber = prefectureCode.toIntOrNull()
    if (prefectureCode.length != 2 || prefectureCode.any { it !in '0'..'9' } || prefectureNumber == null || prefectureNumber !in 1..47) {
        throw RealEventFormatException()
    }
    if (!date.isIsoDate() || !retrievedDate.isIsoDate()) {
        throw RealEventFormatException()
    }
    val sourceUri = runCatching { URI(sourceUrl) }
        .getOrElse { throw RealEventFormatException() }
    val sourceScheme = sourceUri.scheme?.lowercase()
    if ((sourceScheme != "http" && sourceScheme != "https") || sourceUri.host.isNullOrBlank() || sourceUri.rawUserInfo != null) {
        throw RealEventFormatException()
    }

    return RealEvent(
        prefectureCode = prefectureCode,
        prefectureName = prefectureName,
        date = date,
        eventName = eventName,
        venueName = venueName,
        sourceUrl = sourceUrl,
        retrievedDate = retrievedDate,
        endDate = endDate,
        displayUntil = displayUntil,
    )
}

private fun String.isIsoDate(): Boolean =
    length == 10 && runCatching { LocalDate.parse(this) }.isSuccess

private fun JsonObject.requiredString(name: String, maxLength: Int): String {
    val primitive = this[name] as? JsonPrimitive ?: throw RealEventFormatException()
    if (!primitive.isString) throw RealEventFormatException()
    return primitive.content.trim()
        .takeIf { it.isNotEmpty() && it.length <= maxLength }
        ?: throw RealEventFormatException()
}

internal fun InputStream.readBoundedRealEventsBody(): String {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(4_096)
    var totalBytes = 0
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        totalBytes += count
        if (totalBytes > MAX_REAL_EVENTS_BYTES) {
            throw IOException("Real event response is too large")
        }
        output.write(buffer, 0, count)
    }
    return output.toString(Charsets.UTF_8.name())
}

internal class RealEventFetchException : Exception()
internal class RealEventFormatException : Exception()
