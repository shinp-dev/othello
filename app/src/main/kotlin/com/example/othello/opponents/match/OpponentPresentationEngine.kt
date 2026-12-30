package com.example.othello.opponents.match

import com.example.othello.analysis.api.OpponentTensionLevel
import com.example.othello.opponents.OpponentAchievement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One-shot audio requests. Actual audio assets/player are intentionally a separate layer. */
internal enum class OpponentSoundCue {
    HEARTBEAT_TENSE_START,
    HEARTBEAT_CRITICAL_START,
    HEARTBEAT_STOP,
    STONE_PLACED,
    OPPONENT_APPEARED,
    HUMAN_WIN,
    CLUTCH_WIN,
    COMEBACK_WIN,
    HUMAN_LOSS,
    DRAW,
    FIRST_CLEAR,
    MILESTONE_UNLOCKED,
    PACK_COMPLETE,
}

internal data class OpponentBoardEffect(
    val alpha: Float,
    val pulseAmplitude: Float,
    val pulsePeriodMs: Int,
)

internal data class OpponentPresentationState(
    val tension: OpponentTensionLevel = OpponentTensionLevel.CALM,
) {
    val boardEffect: OpponentBoardEffect
        get() = when (tension) {
            OpponentTensionLevel.CALM -> OpponentBoardEffect(
                alpha = 1f,
                pulseAmplitude = 0f,
                pulsePeriodMs = 1_000,
            )
            OpponentTensionLevel.TENSE -> OpponentBoardEffect(
                alpha = 0.97f,
                pulseAmplitude = 0.003f,
                pulsePeriodMs = 1_100,
            )
            OpponentTensionLevel.CRITICAL -> OpponentBoardEffect(
                alpha = 0.93f,
                pulseAmplitude = 0.006f,
                pulsePeriodMs = 700,
            )
        }
}

internal sealed interface OpponentPresentationEvent {
    data class DecisionReady(val tension: OpponentTensionLevel) : OpponentPresentationEvent
    data object MovePlaced : OpponentPresentationEvent
    data object OpponentAppeared : OpponentPresentationEvent
    data object Reset : OpponentPresentationEvent
}

internal fun interface OpponentSoundOutput {
    fun emit(cue: OpponentSoundCue)
}

internal enum class OpponentMatchOutcome { WIN, LOSS, DRAW }

/** One result drives the dialog and sound, including first-clear precedence. */
internal data class OpponentMatchResult(
    val outcome: OpponentMatchOutcome,
    val achievement: OpponentAchievement = OpponentAchievement.NONE,
    val winHighlight: OpponentWinHighlight = OpponentWinHighlight.NONE,
) : OpponentPresentationEvent

internal class OpponentPresentationEngine(
    private val soundOutput: OpponentSoundOutput,
) {
    private val mutableState = MutableStateFlow(OpponentPresentationState())
    val state: StateFlow<OpponentPresentationState> = mutableState.asStateFlow()
    private var matchFinished = false

    fun accept(event: OpponentPresentationEvent) {
        when (event) {
            is OpponentPresentationEvent.DecisionReady -> if (!matchFinished) applyTension(event.tension)
            OpponentPresentationEvent.MovePlaced -> if (!matchFinished) onMovePlaced()
            OpponentPresentationEvent.OpponentAppeared -> if (!matchFinished) {
                soundOutput.emit(OpponentSoundCue.OPPONENT_APPEARED)
            }
            is OpponentMatchResult -> onMatchFinished(event)
            OpponentPresentationEvent.Reset -> reset()
        }
    }

    private fun applyTension(next: OpponentTensionLevel) {
        val previous = mutableState.value.tension
        if (previous == next) return

        stopHeartbeatIfNeeded(previous)
        mutableState.value = OpponentPresentationState(next)
        when (next) {
            OpponentTensionLevel.CALM -> Unit
            OpponentTensionLevel.TENSE -> soundOutput.emit(OpponentSoundCue.HEARTBEAT_TENSE_START)
            OpponentTensionLevel.CRITICAL -> {
                soundOutput.emit(OpponentSoundCue.HEARTBEAT_CRITICAL_START)
            }
        }
    }

    private fun onMovePlaced() {
        stopHeartbeatIfNeeded(mutableState.value.tension)
        mutableState.value = OpponentPresentationState()
        soundOutput.emit(OpponentSoundCue.STONE_PLACED)
    }

    private fun onMatchFinished(event: OpponentMatchResult) {
        if (matchFinished) return
        matchFinished = true
        stopHeartbeatIfNeeded(mutableState.value.tension)
        mutableState.value = OpponentPresentationState()

        val cue = when {
            event.achievement == OpponentAchievement.PACK_COMPLETE -> OpponentSoundCue.PACK_COMPLETE
            event.achievement == OpponentAchievement.MILESTONE -> OpponentSoundCue.MILESTONE_UNLOCKED
            event.achievement == OpponentAchievement.FIRST_CLEAR -> OpponentSoundCue.FIRST_CLEAR
            event.winHighlight == OpponentWinHighlight.COMEBACK -> OpponentSoundCue.COMEBACK_WIN
            event.winHighlight == OpponentWinHighlight.CLUTCH -> OpponentSoundCue.CLUTCH_WIN
            event.outcome == OpponentMatchOutcome.WIN -> OpponentSoundCue.HUMAN_WIN
            event.outcome == OpponentMatchOutcome.LOSS -> OpponentSoundCue.HUMAN_LOSS
            else -> OpponentSoundCue.DRAW
        }
        soundOutput.emit(cue)
    }

    private fun reset() {
        stopHeartbeatIfNeeded(mutableState.value.tension)
        mutableState.value = OpponentPresentationState()
        matchFinished = false
    }

    private fun stopHeartbeatIfNeeded(level: OpponentTensionLevel) {
        if (level != OpponentTensionLevel.CALM) soundOutput.emit(OpponentSoundCue.HEARTBEAT_STOP)
    }
}
