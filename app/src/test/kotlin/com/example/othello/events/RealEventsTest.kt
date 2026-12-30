package com.example.othello.events

import com.example.othello.opponents.catalog.OpponentPackSnapshot
import com.example.othello.startup.AppContentLoader
import com.example.othello.ui.tryOpenLink
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealEventsTest {
    @Test
    fun decoderSortsNorthToSouthThenByDateAndEventName() {
        val events = decodeRealEvents(
            """
            [
              {
                "prefectureCode": "27",
                "prefectureName": "大阪府",
                "date": "2026-11-03",
                "eventName": "オセロ交流会",
                "venueName": "大阪ホール",
                "sourceUrl": "https://example.com/osaka",
                "retrievedDate": "2026-09-12"
              },
              {
                "prefectureCode": "13",
                "prefectureName": "東京都",
                "date": "2026-10-18",
                "eventName": "親子オセロ体験会",
                "venueName": "東京会館",
                "sourceUrl": "https://example.com/tokyo-family",
                "retrievedDate": "2026-09-11"
              },
              {
                "prefectureCode": "01",
                "prefectureName": "北海道",
                "date": "2026-12-01",
                "eventName": "札幌オセロ会",
                "venueName": "札幌センター",
                "sourceUrl": "https://example.com/hokkaido",
                "retrievedDate": "2026-09-10"
              },
              {
                "prefectureCode": "13",
                "prefectureName": "東京都",
                "date": "2026-10-18",
                "eventName": "オセロ教室",
                "venueName": "東京文化館",
                "sourceUrl": "https://example.com/tokyo-class",
                "retrievedDate": "2026-09-09"
              }
            ]
            """.trimIndent(),
        )

        assertEquals(
            listOf(
                "01|2026-12-01|札幌オセロ会",
                "13|2026-10-18|オセロ教室",
                "13|2026-10-18|親子オセロ体験会",
                "27|2026-11-03|オセロ交流会",
            ),
            events.map { "${it.prefectureCode}|${it.date}|${it.eventName}" },
        )
        assertEquals("2026-09-10", events.first().retrievedDate)
    }

    @Test
    fun decoderRejectsInvalidPrefectureDateRetrievedDateAndSourceUrl() {
        val base = """
            [{
              "prefectureCode": "%s",
              "prefectureName": "東京都",
              "date": "%s",
              "eventName": "イベント",
              "venueName": "会場",
              "sourceUrl": "%s",
              "retrievedDate": "%s"
            }]
        """.trimIndent()

        assertFailsWith<RealEventFormatException> {
            decodeRealEvents(
                base.format("99", "2026-10-18", "https://example.com/event", "2026-09-12"),
            )
        }
        assertFailsWith<RealEventFormatException> {
            decodeRealEvents(
                base.format("13", "2026-02-30", "https://example.com/event", "2026-09-12"),
            )
        }
        assertFailsWith<RealEventFormatException> {
            decodeRealEvents(
                base.format("13", "2026-10-18", "https://example.com/event", "2026-02-30"),
            )
        }
        assertFailsWith<RealEventFormatException> {
            decodeRealEvents(
                base.format("13", "2026-10-18", "intent://example", "2026-09-12"),
            )
        }
    }

    @Test
    fun fetcherLoadsConfiguredEndpointAndDecodesResponse() = runBlocking {
        var requestedUrl: String? = null
        val fetcher = GitHubRealEventFetcher(
            transport = RealEventHttpTransport { url ->
                requestedUrl = url
                RealEventHttpResponse(
                    statusCode = 200,
                    body = """
                        [{
                          "prefectureCode": "13",
                          "prefectureName": "東京都",
                          "date": "2026-10-18",
                          "eventName": "イベント",
                          "venueName": "会場",
                          "sourceUrl": "https://example.com/event",
                          "retrievedDate": "2026-09-12"
                        }]
                    """.trimIndent(),
                )
            },
            endpoint = "https://example.com/events.json",
        )

        val events = fetcher.fetch()

        assertEquals("https://example.com/events.json", requestedUrl)
        assertEquals(1, events.size)
        assertEquals("イベント", events.single().eventName)
        assertEquals("2026-09-12", events.single().retrievedDate)
    }

    @Test
    fun fetcherRejectsNonSuccessfulResponse() {
        val fetcher = GitHubRealEventFetcher(
            transport = RealEventHttpTransport {
                RealEventHttpResponse(statusCode = 503, body = "")
            },
        )

        assertFailsWith<RealEventFetchException> {
            runBlocking { fetcher.fetch() }
        }
    }

    @Test fun listingUsesInclusiveEndAndOptionalEarlierCutoff() {
        val single = RealEvent("13", "Tokyo", "2027-01-04", "Game", "Hall", "https://example.org", "2026-12-03")
        val today = java.time.LocalDate.parse("2027-01-05")
        assertEquals(false, single.isListed(today))
        assertEquals(true, single.copy(endDate = "2027-01-06", displayUntil = "2027-01-05").isListed(today))
        assertEquals(false, single.copy(endDate = "2027-01-06", displayUntil = "2027-01-04").isListed(today))
    }

    private val event = """
        {"prefectureCode":"13","prefectureName":"東京都","date":"2027-01-04",
         "endDate":"2027-01-07","displayUntil":"2027-01-05","eventName":"体験会",
         "venueName":"会場","sourceUrl":"https://example.com/event","retrievedDate":"2026-12-03"}
    """.trimIndent()

    private val beforeMidnight = Clock.fixed(Instant.parse("2027-01-05T14:59:59Z"), ZoneOffset.UTC)
    private val midnight = Clock.fixed(Instant.parse("2027-01-05T15:00:00Z"), ZoneOffset.UTC)
    private val offline = RealEventFetcher { throw IOException("private details") }

    private fun withCache(block: suspend (File) -> Unit) {
        val directory = Files.createTempDirectory("events-test").toFile()
        try {
            runBlocking { block(File(directory, "events.json")) }
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun skipsBadSiblingsButRejectsWhollyInvalidResponses() {
        val badLink = event.replace("https://example.com", "https://user@example.com")
        val badEnd = event.replace("2027-01-07", "2027-01-03")
        assertEquals(1, decodeRealEvents("[null,{},$badLink,$event,$badEnd]").size)
        for (broken in listOf("[null,{},$badLink,$badEnd]", "{}", "not-json", "[" + "0,".repeat(500) + "0]")) {
            assertFailsWith<RealEventFormatException> { decodeRealEvents(broken) }
        }
        assertEquals(emptyList(), decodeRealEvents("[]"))
    }

    @Test fun cachesValidRowsAndRechecksTheJapanDateOnEveryUse() = withCache { file ->
        val expired = event.replace("2027-01-05", "2027-01-04")
        val fresh = RealEventFetcher { decodeRealEvents("[$event,$event,$expired,{}]") }
        val expected = decodeRealEvents("[$event]")
        assertEquals(RealEventUiState.Loaded(expected), loadRealEvents(fresh, file, beforeMidnight))
        assertEquals(expected, decodeRealEvents(file.readText()))
        val saved = loadRealEvents(offline, file, beforeMidnight)
        assertEquals(RealEventUiState.Loaded(expected, needsUpdate = true), saved)
        assertEquals(RealEventUiState.Failed, loadRealEvents(offline, file, midnight))
        assertEquals(RealEventUiState.Failed, saved.forEventDay(java.time.LocalDate.parse("2027-01-06")))
    }

    @Test fun invalidRefreshPreservesGoodFileWhileSuccessfulEmptyRefreshClearsIt() = withCache { file ->
        val original = "[$event]"
        file.writeText(original)
        val diagnostics = mutableListOf<RealEventIssue>()
        val broken = RealEventFetcher { decodeRealEvents("[{}]") }
        val fallback = loadRealEvents(broken, file, beforeMidnight) { diagnostics.add(it) }
        assertEquals(RealEventUiState.Loaded(decodeRealEvents(original), needsUpdate = true), fallback)
        assertEquals(listOf(RealEventIssue.INVALID_FEED), diagnostics)
        assertEquals(original, file.readText())
        assertEquals(RealEventUiState.Loaded(emptyList()), loadRealEvents(RealEventFetcher { emptyList() }, file, beforeMidnight))
        assertEquals(RealEventUiState.Failed, loadRealEvents(offline, file, beforeMidnight))
    }

    @Test fun corruptedCacheFailsSafelyAndCancellationDoesNotUseStaleData() = withCache { file ->
        file.writeText("{")
        val diagnostics = mutableListOf<RealEventIssue>()
        val result = loadRealEvents(offline, file, beforeMidnight) { diagnostics.add(it) }
        assertEquals(RealEventUiState.Failed, result)
        assertEquals(listOf(RealEventIssue.FETCH_FAILED, RealEventIssue.CACHE_READ_FAILED), diagnostics)
        file.writeText("[$event]")
        assertFailsWith<CancellationException> {
            loadRealEvents(RealEventFetcher { throw CancellationException() }, file, beforeMidnight)
        }
    }

    @Test fun readingPreparedEventsNeverRefetchesAndOnlyExplicitUpdateRecoversFromOffline() = withCache { file ->
        file.writeText("[$event]")
        val cached = decodeRealEvents(file.readText())
        val updated = cached.map { it.copy(eventName = "更新後の体験会") }
        var requests = 0
        val fetcher = RealEventFetcher {
            if (++requests == 1) throw IOException()
            updated
        }
        val loader = AppContentLoader(
            { OpponentPackSnapshot(emptyList()) },
            { com.example.othello.analysis.api.OfficialEvaluationAsset("official", "hash") },
            { loadRealEvents(fetcher, file, beforeMidnight) },
            { _, failure -> throw failure },
        )
        assertTrue(loader.prepare().needsEvents)
        repeat(3) {
            assertEquals(RealEventUiState.Loaded(cached, needsUpdate = true), loader.prepare().events)
        }
        assertEquals(1, requests)
        assertEquals(cached, decodeRealEvents(file.readText()))
        assertTrue(!loader.prepare(retryFailed = true).needsEvents)
        assertEquals(2, requests)
        assertEquals(RealEventUiState.Loaded(updated), loader.prepare().events)
        assertEquals(updated, decodeRealEvents(file.readText()))
        assertEquals(RealEventUiState.Loaded(emptyList()), loader.prepare().events.forEventDay(java.time.LocalDate.parse("2027-01-06")))
    }

    @Test fun malformedFeedWithoutCacheRequestsUpdateAndValidEmptyFeedRecovers() = withCache { file ->
        val issues = mutableListOf<RealEventIssue>()
        var response = "[{}]"
        val fetcher = RealEventFetcher { decodeRealEvents(response) }
        suspend fun refresh() = loadRealEvents(fetcher, file, beforeMidnight) {
            issues.add(it)
        }
        assertEquals(RealEventUiState.Failed, refresh())
        assertEquals(listOf(RealEventIssue.INVALID_FEED), issues)
        response = "[]"
        assertEquals(RealEventUiState.Loaded(emptyList()), refresh())
    }

    @Test fun storageFailureRequestsUpdateButStillShowsTheDownloadedEvents() = withCache { file ->
        val issues = mutableListOf<RealEventIssue>()
        val events = decodeRealEvents("[$event]")
        val result = loadRealEvents(RealEventFetcher { events }, File(file, "missing/child.json"), beforeMidnight) {
            issues.add(it)
        }
        assertEquals(RealEventUiState.Loaded(events, needsUpdate = true), result)
        assertEquals(listOf(RealEventIssue.CACHE_WRITE_FAILED), issues)
    }

    @Test fun missingBrowserDoesNotCrashOrClaimSuccess() {
        val url = "https://example.org"
        assertEquals(true, tryOpenLink(url) { assertEquals(url, it) })
        assertEquals(false, tryOpenLink(url) { throw IllegalArgumentException("no browser") })
        assertEquals(false, tryOpenLink(url) { throw SecurityException() })
    }
}
