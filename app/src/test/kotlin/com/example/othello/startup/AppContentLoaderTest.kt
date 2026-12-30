package com.example.othello.startup

import com.example.othello.analysis.api.OfficialEvaluationAsset
import com.example.othello.events.RealEventUiState
import com.example.othello.opponents.catalog.OpponentPackDiagnostic
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Test

class AppContentLoaderTest {
    private val opponents = OpponentPackSnapshot(emptyList())
    private val official = OfficialEvaluationAsset("standard/eval.dat", "a".repeat(64))
    private val events = RealEventUiState.Loaded(emptyList())

    @Test fun waitsForAllSourcesAndReusesOneResultAcrossNewScreens() = runBlocking {
        val unblock = CompletableDeferred<Unit>()
        var calls = 0
        val loader = AppContentLoader(
            { opponents }, { calls++; unblock.await(); official }, { events }, { _, error -> throw error },
        )
        val first = async { loader.prepare() }
        val second = async { loader.prepare() }
        unblock.complete(Unit)
        val result = first.await()
        assertSame(result, second.await())
        assertSame(result, loader.prepare(retryFailed = true))
        assertSame(opponents, result.opponents)
        assertSame(official, result.evaluation)
        assertSame(events, result.events)
        assertFalse(result.needsUpdate)
        assertEquals(1, calls)
    }

    @Test fun offlineEvaluationDoesNotBlockLocalDataAndOnlyRetriesWhenAsked() = runBlocking {
        var evaluationCalls = 0
        var catalogCalls = 0
        var eventCalls = 0
        val loader = AppContentLoader(
            { catalogCalls++; opponents },
            { if (++evaluationCalls == 1) throw IOException(); official },
            { eventCalls++; events },
            { tag, _ -> assertEquals("OfficialEvaluation", tag) },
        )
        val offline = loader.prepare()
        assertNull(offline.evaluation)
        assertTrue(offline.needsUpdate)
        assertSame(opponents, offline.opponents)
        assertSame(events, offline.events)
        assertSame(offline, loader.prepare())
        assertFalse(loader.prepare(retryFailed = true).needsUpdate)
        assertEquals(listOf(1, 2, 1), listOf(catalogCalls, evaluationCalls, eventCalls))
    }

    @Test fun partialCatalogAndCachedEventsSurviveUntilSuccessfulUpdate() = runBlocking {
        val partial = opponents.copy(diagnostics = listOf(OpponentPackDiagnostic("one", "broken")))
        val cached = events.copy(needsUpdate = true)
        var attempt = 0
        var officialCalls = 0
        val loader = AppContentLoader(
            { when (attempt) { 0 -> partial; 1 -> throw IOException(); else -> opponents } },
            { officialCalls++; official },
            { if (attempt < 2) cached else events },
            { _, _ -> },
        )
        val first = loader.prepare()
        assertTrue(first.needsUpdate)
        assertSame(partial, first.opponents)
        assertSame(cached, first.events)
        attempt++
        assertSame(partial, loader.prepare(true).opponents)
        attempt++
        assertFalse(loader.prepare(true).needsUpdate)
        assertEquals(1, officialCalls)
    }

    @Test fun invalidSourcesCanRecoverWithoutRestartingTheApp() = runBlocking {
        var offline = true
        val loader = AppContentLoader(
            { if (offline) throw IOException(); opponents },
            { if (offline) throw IOException(); official },
            { if (offline) throw IOException(); events },
            { _, _ -> },
        )
        val result = loader.prepare()
        assertNull(result.evaluation)
        assertNull(result.opponents)
        assertSame(RealEventUiState.Failed, result.events)
        offline = false
        assertFalse(loader.prepare(true).needsUpdate)
    }

    @Test fun cancellationDoesNotCacheAPartialResult() = runBlocking {
        var cancelled = true
        val loader = AppContentLoader(
            { if (cancelled) throw CancellationException(); opponents },
            { official }, { events }, { _, error -> throw error },
        )
        assertFailsWith<CancellationException> { loader.prepare() }
        cancelled = false
        assertFalse(loader.prepare().needsUpdate)
    }
}
