package com.example.othello

import android.app.Application
import android.util.Log
import com.example.othello.analysis.edax.OfficialEvaluationDataManager
import com.example.othello.events.GitHubRealEventFetcher
import com.example.othello.events.loadRealEvents
import com.example.othello.opponents.catalog.androidOpponentPackRepository
import com.example.othello.startup.AppContentLoader
import com.example.othello.storage.JsonFileLocalGameRecordStore
import com.example.othello.storage.JsonFilePositionReviewStore
import com.example.othello.storage.JsonFileTheoryAnalysisCache
import com.example.othello.storage.JsonFileTheorySessionStore
import com.example.othello.storage.LocalGameRecordPersistenceProcessOwner
import com.example.othello.storage.TheorySessionPersistenceProcessOwner
import java.io.File

/** Process-level owners for device-only app services. */
class OthelloApplication : Application() {
    val localGameRecordStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        JsonFileLocalGameRecordStore(this)
    }

    val localGameRecordPersistence by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        LocalGameRecordPersistenceProcessOwner(localGameRecordStore)
    }

    val positionReviewStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        JsonFilePositionReviewStore(this)
    }

    val theorySessionStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        JsonFileTheorySessionStore(this)
    }

    val theorySessionPersistence by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TheorySessionPersistenceProcessOwner(theorySessionStore)
    }

    val theoryAnalysisCache by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        JsonFileTheoryAnalysisCache(this)
    }

    internal val contentLoader by lazy {
        val catalog = androidOpponentPackRepository(this)
        AppContentLoader(
            loadOpponents = {
                catalog.prepareForEntry().also { snapshot ->
                    snapshot.diagnostics.forEach { Log.w("OpponentCatalog", "${it.packId ?: "index"}: ${it.message}") }
                }
            },
            loadEvaluation = {
                val official = OfficialEvaluationDataManager(this)
                check(official.nativeAvailable)
                official.prepare()
            },
            loadEvents = {
                loadRealEvents(GitHubRealEventFetcher(), File(cacheDir, "real-events-v1.json")) {
                    Log.w("ChanrivaEvents", it.name)
                }
            },
            report = { tag, failure -> Log.w(tag, failure.javaClass.simpleName) },
        )
    }
}
