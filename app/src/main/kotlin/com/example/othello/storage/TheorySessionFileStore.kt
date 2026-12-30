package com.example.othello.storage

import android.content.Context
import com.example.othello.theory.TheoryExplorationSession
import com.example.othello.theory.TheorySessionJson
import com.example.othello.theory.TheorySessionPersistenceCoordinator
import com.example.othello.theory.TheorySessionSnapshot
import com.example.othello.theory.TheorySessionStore
import java.io.File
import java.nio.file.Files
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** App-private temporary session; it is intentionally separate from saved game records. */
class JsonFileTheorySessionStore private constructor(
    private val file: File,
    private val mutex: Mutex,
) : TheorySessionStore {
    constructor(context: Context) : this(
        File(context.applicationContext.filesDir, "theory-exploration-session.json"),
        Mutex(),
    )

    internal constructor(file: File) : this(file, Mutex())

    override suspend fun load(): TheorySessionSnapshot? = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (Files.notExists(file.toPath())) return@withContext null
            // Read errors are not evidence that the session is malformed.
            val encoded = file.readText()
            try {
                TheorySessionJson.decode(encoded).also { snapshot ->
                    require(TheoryExplorationSession.restore(snapshot) != null) {
                        "theory session failed semantic validation"
                    }
                }
            } catch (_: IllegalArgumentException) {
                quarantineCorruptFile()
                null
            }
        }
    }

    override suspend fun save(snapshot: TheorySessionSnapshot) = mutex.withLock {
        withContext(Dispatchers.IO) {
            require(TheoryExplorationSession.restore(snapshot) != null) {
                "refusing to persist an invalid theory session"
            }
            file.writeStoreText(TheorySessionJson.encode(snapshot))
        }
    }

    private fun quarantineCorruptFile() {
        val source = file.toPath()
        val quarantine = source.resolveSibling("${file.name}.corrupt-${UUID.randomUUID()}.json")
        // Never signal a fresh start if we could not preserve the original.
        Files.move(source, quarantine)
    }
}

/** Keeps the latest temporary-session write alive when its screen leaves composition. */
class TheorySessionPersistenceProcessOwner(
    store: TheorySessionStore,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AutoCloseable {
    private val processScope = CoroutineScope(SupervisorJob() + dispatcher)
    val coordinator = TheorySessionPersistenceCoordinator(store, processScope)

    override fun close() {
        processScope.cancel()
    }
}
