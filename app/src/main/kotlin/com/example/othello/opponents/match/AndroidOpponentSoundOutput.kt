package com.example.othello.opponents.match

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.othello.R
import com.example.othello.study.settings.AudioSettingsStore

/**
 * Android adapter for opponent presentation sounds.
 *
 * The domain/presentation layer emits semantic [OpponentSoundCue] values; this class is the only
 * place that knows about Android audio APIs, bundled raw resources, volumes, and playback rates.
 * Study mode never instantiates this adapter.
 */
internal class AndroidOpponentSoundOutput(
    context: Context,
) : OpponentSoundOutput, AutoCloseable {
    private enum class AudioAsset(val resourceId: Int) {
        HEARTBEAT(R.raw.opponent_heartbeat),
        STONE_PLACE(R.raw.opponent_stone_place),
        OPPONENT_APPEAR(R.raw.opponent_appear),
        HUMAN_WIN(R.raw.opponent_human_win),
        HUMAN_LOSS(R.raw.opponent_human_loss),
        DRAW(R.raw.opponent_draw),
        FIRST_CLEAR(R.raw.opponent_first_clear),
        PACK_COMPLETE(R.raw.opponent_pack_complete),
    }

    private data class OneShotSpec(
        val asset: AudioAsset,
        val volume: Float,
        val rate: Float = 1f,
    )

    private enum class HeartbeatMode(
        val volume: Float,
        val rate: Float,
    ) {
        TENSE(volume = 0.28f, rate = 0.95f),
        CRITICAL(volume = 0.46f, rate = 1.35f),
    }

    private val enabled = AudioSettingsStore(context).opponentSounds
    private val lock = Any()
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val sampleIds = mutableMapOf<AudioAsset, Int>()
    private val loadedSampleIds = mutableSetOf<Int>()
    private val pendingOneShots = ArrayDeque<OpponentSoundCue>()

    private var desiredHeartbeat: HeartbeatMode? = null
    private var heartbeatStreamId = NO_STREAM
    private var hostActive = true
    private var closed = false

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            synchronized(lock) {
                if (closed || status != LOAD_SUCCESS) return@synchronized
                loadedSampleIds += sampleId
                flushPendingForLocked(sampleId)
                if (sampleIds[AudioAsset.HEARTBEAT] == sampleId) syncHeartbeatLocked()
            }
        }
        synchronized(lock) {
            AudioAsset.entries.forEach { asset ->
                sampleIds[asset] = soundPool.load(context.applicationContext, asset.resourceId, LOAD_PRIORITY)
            }
        }
    }

    override fun emit(cue: OpponentSoundCue) {
        if (!enabled) return
        synchronized(lock) {
            if (closed) return
            when (cue) {
                OpponentSoundCue.HEARTBEAT_TENSE_START -> setHeartbeatLocked(HeartbeatMode.TENSE)
                OpponentSoundCue.HEARTBEAT_CRITICAL_START -> setHeartbeatLocked(HeartbeatMode.CRITICAL)
                OpponentSoundCue.HEARTBEAT_STOP -> clearHeartbeatLocked()
                else -> {
                    if (!hostActive) return
                    if (cue.isTerminalResultCue()) pendingOneShots.clear()
                    playOrQueueOneShotLocked(cue)
                }
            }
        }
    }

    /** Pause opponent sounds while the app is not in the foreground. */
    fun onHostStop() {
        synchronized(lock) {
            if (closed || !hostActive) return
            hostActive = false
            soundPool.autoPause()
        }
    }

    /** Resume an interrupted heartbeat, but never replay stale one-shot effects. */
    fun onHostStart() {
        synchronized(lock) {
            if (closed || hostActive) return
            hostActive = true
            soundPool.autoResume()
            syncHeartbeatLocked()
        }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            desiredHeartbeat = null
            pendingOneShots.clear()
            stopHeartbeatStreamLocked()
            soundPool.release()
            loadedSampleIds.clear()
            sampleIds.clear()
        }
    }

    private fun setHeartbeatLocked(mode: HeartbeatMode) {
        if (desiredHeartbeat == mode && heartbeatStreamId != NO_STREAM) return
        desiredHeartbeat = mode
        stopHeartbeatStreamLocked()
        syncHeartbeatLocked()
    }

    private fun clearHeartbeatLocked() {
        desiredHeartbeat = null
        stopHeartbeatStreamLocked()
    }

    private fun syncHeartbeatLocked() {
        if (!hostActive || closed || heartbeatStreamId != NO_STREAM) return
        val mode = desiredHeartbeat ?: return
        val sampleId = sampleIds[AudioAsset.HEARTBEAT] ?: return
        if (sampleId !in loadedSampleIds) return

        heartbeatStreamId = soundPool.play(
            sampleId,
            mode.volume,
            mode.volume,
            PLAYBACK_PRIORITY,
            LOOP_FOREVER,
            mode.rate,
        )
    }

    private fun stopHeartbeatStreamLocked() {
        if (heartbeatStreamId == NO_STREAM) return
        soundPool.stop(heartbeatStreamId)
        heartbeatStreamId = NO_STREAM
    }

    private fun playOrQueueOneShotLocked(cue: OpponentSoundCue) {
        val spec = cue.oneShotSpec() ?: return
        val sampleId = sampleIds[spec.asset] ?: return
        if (sampleId in loadedSampleIds) {
            playOneShotLocked(sampleId, spec)
        } else if (pendingOneShots.size < MAX_PENDING_ONE_SHOTS) {
            pendingOneShots.addLast(cue)
        }
    }

    private fun flushPendingForLocked(loadedSampleId: Int) {
        if (!hostActive || pendingOneShots.isEmpty()) return
        val pendingCount = pendingOneShots.size
        repeat(pendingCount) {
            val cue = pendingOneShots.removeFirst()
            val spec = cue.oneShotSpec()
            val sampleId = spec?.let { sampleIds[it.asset] }
            if (spec != null && sampleId == loadedSampleId) {
                playOneShotLocked(loadedSampleId, spec)
            } else {
                pendingOneShots.addLast(cue)
            }
        }
    }

    private fun playOneShotLocked(sampleId: Int, spec: OneShotSpec) {
        soundPool.play(
            sampleId,
            spec.volume,
            spec.volume,
            PLAYBACK_PRIORITY,
            NO_LOOP,
            spec.rate,
        )
    }

    private fun OpponentSoundCue.oneShotSpec(): OneShotSpec? = when (this) {
        OpponentSoundCue.STONE_PLACED -> OneShotSpec(AudioAsset.STONE_PLACE, volume = 0.55f)
        OpponentSoundCue.OPPONENT_APPEARED -> OneShotSpec(AudioAsset.OPPONENT_APPEAR, volume = 0.62f)
        OpponentSoundCue.HUMAN_WIN -> OneShotSpec(AudioAsset.HUMAN_WIN, volume = 0.72f)
        OpponentSoundCue.CLUTCH_WIN -> OneShotSpec(AudioAsset.HUMAN_WIN, volume = 0.82f, rate = 1.08f)
        OpponentSoundCue.COMEBACK_WIN -> OneShotSpec(AudioAsset.FIRST_CLEAR, volume = 0.86f, rate = 0.92f)
        OpponentSoundCue.HUMAN_LOSS -> OneShotSpec(AudioAsset.HUMAN_LOSS, volume = 0.64f)
        OpponentSoundCue.DRAW -> OneShotSpec(AudioAsset.DRAW, volume = 0.60f)
        OpponentSoundCue.FIRST_CLEAR -> OneShotSpec(AudioAsset.FIRST_CLEAR, volume = 0.82f)
        OpponentSoundCue.MILESTONE_UNLOCKED -> OneShotSpec(
            AudioAsset.PACK_COMPLETE,
            volume = 0.86f,
            rate = 0.78f,
        )
        OpponentSoundCue.PACK_COMPLETE -> OneShotSpec(AudioAsset.PACK_COMPLETE, volume = 0.88f)
        OpponentSoundCue.HEARTBEAT_TENSE_START,
        OpponentSoundCue.HEARTBEAT_CRITICAL_START,
        OpponentSoundCue.HEARTBEAT_STOP,
        -> null
    }

    private fun OpponentSoundCue.isTerminalResultCue(): Boolean = when (this) {
        OpponentSoundCue.HUMAN_WIN,
        OpponentSoundCue.CLUTCH_WIN,
        OpponentSoundCue.COMEBACK_WIN,
        OpponentSoundCue.HUMAN_LOSS,
        OpponentSoundCue.DRAW,
        OpponentSoundCue.FIRST_CLEAR,
        OpponentSoundCue.MILESTONE_UNLOCKED,
        OpponentSoundCue.PACK_COMPLETE,
        -> true
        else -> false
    }

    private companion object {
        const val MAX_STREAMS = 6
        const val MAX_PENDING_ONE_SHOTS = 12
        const val LOAD_PRIORITY = 1
        const val LOAD_SUCCESS = 0
        const val PLAYBACK_PRIORITY = 1
        const val LOOP_FOREVER = -1
        const val NO_LOOP = 0
        const val NO_STREAM = 0
    }
}
