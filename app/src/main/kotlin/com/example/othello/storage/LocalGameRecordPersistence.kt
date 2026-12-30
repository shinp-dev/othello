package com.example.othello.storage

import com.example.othello.records.LocalGameRecord
import com.example.othello.records.LocalGameRecordStore
import java.util.concurrent.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LocalRecordSaveStatus {
    PENDING,
    SAVING,
    SAVED,
    FAILED,
    DISCARDING,
    DISCARDED,
    DISCARD_FAILED,
}

data class LocalRecordSaveState(
    val localId: String,
    val status: LocalRecordSaveStatus,
    val errorMessage: String? = null,
)

/**
 * Owns completed local-record writes independently from the match screen.
 * Production supplies the process-owned scope from [LocalGameRecordPersistenceProcessOwner].
 */
class LocalGameRecordPersistenceCoordinator(
    private val store: LocalGameRecordStore,
    private val scope: CoroutineScope,
) {
    private val states = MutableStateFlow<Map<String, LocalRecordSaveState>>(emptyMap())
    private val records = mutableMapOf<String, LocalGameRecord>()
    private val jobs = mutableMapOf<String, Job>()

    val saveStates: StateFlow<Map<String, LocalRecordSaveState>> = states.asStateFlow()

    fun enqueue(record: LocalGameRecord): Job? = synchronized(this) {
        val id = record.localId
        val status = states.value[id]?.status
        when (status) {
            LocalRecordSaveStatus.DISCARDING -> return@synchronized jobs[id]
            LocalRecordSaveStatus.DISCARDED, LocalRecordSaveStatus.DISCARD_FAILED -> return@synchronized null
            else -> Unit
        }
        val existing = records.putIfAbsent(id, record)
        require(existing == null || existing == record) { "localId collision: $id" }
        if (status == LocalRecordSaveStatus.SAVED) return@synchronized null
        jobs[id]?.takeIf { it.isActive }?.let { return@synchronized it }
        startWrite(id, discard = false) { store.save(record) }
    }

    /** Terminal undo must wait for any in-flight save, even if it ignores cancellation. */
    fun discard(localId: String): Job? = synchronized(this) {
        if (localId !in records) return@synchronized null
        val priorJob = jobs[localId]
        if (states.value[localId]?.status == LocalRecordSaveStatus.DISCARDING) return@synchronized priorJob
        startWrite(localId, discard = true) {
            priorJob?.cancelAndJoin()
            store.delete(localId)
        }
    }

    /** Called under the coordinator lock. Only the latest job may publish a result. */
    private fun startWrite(localId: String, discard: Boolean, write: suspend () -> Unit): Job {
        lateinit var job: Job
        fun complete(status: LocalRecordSaveStatus, error: String? = null) = synchronized(this) {
            if (jobs[localId] !== job) return@synchronized
            jobs.remove(localId)
            if (status == LocalRecordSaveStatus.DISCARDED) records.remove(localId)
            setState(localId, status, error)
        }

        job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                write()
                complete(if (discard) LocalRecordSaveStatus.DISCARDED else LocalRecordSaveStatus.SAVED)
            } catch (cancelled: CancellationException) {
                complete(if (discard) LocalRecordSaveStatus.DISCARD_FAILED else LocalRecordSaveStatus.PENDING, cancelled.message)
                throw cancelled
            } catch (failure: Throwable) {
                complete(if (discard) LocalRecordSaveStatus.DISCARD_FAILED else LocalRecordSaveStatus.FAILED, failure.message)
            }
        }
        jobs[localId] = job
        setState(localId, if (discard) LocalRecordSaveStatus.DISCARDING else LocalRecordSaveStatus.SAVING)
        job.start()
        return job
    }

    fun retry(localId: String): Job? = synchronized(this) {
        when (states.value[localId]?.status) {
            LocalRecordSaveStatus.DISCARD_FAILED -> discard(localId)
            LocalRecordSaveStatus.FAILED,
            LocalRecordSaveStatus.PENDING -> records[localId]?.let(::enqueue)
            else -> null
        }
    }

    private fun setState(localId: String, status: LocalRecordSaveStatus, errorMessage: String? = null) {
        states.value = states.value + (localId to LocalRecordSaveState(localId, status, errorMessage))
    }
}

/**
 * Process-lifetime owner for formal local match records.
 * Activity destruction never cancels this scope; only process teardown does.
 */
class LocalGameRecordPersistenceProcessOwner(
    store: LocalGameRecordStore,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AutoCloseable {
    private val processScope = CoroutineScope(SupervisorJob() + dispatcher)
    val coordinator = LocalGameRecordPersistenceCoordinator(store, processScope)

    override fun close() {
        processScope.cancel()
    }
}
