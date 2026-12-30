package com.example.othello.opponents.match

import com.example.othello.analysis.api.OpponentTensionLevel
import com.example.othello.opponents.OpponentAchievement
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class OpponentPresentationEngineTest {
    @Test
    fun tensionTransitionsDriveBoardStateAndHeartbeatCues() {
        val sound = RecordingSoundOutput()
        val engine = OpponentPresentationEngine(sound)

        engine.accept(OpponentPresentationEvent.DecisionReady(OpponentTensionLevel.TENSE))
        assertEquals(OpponentTensionLevel.TENSE, engine.state.value.tension)
        assertEquals(listOf(OpponentSoundCue.HEARTBEAT_TENSE_START), sound.cues)

        engine.accept(OpponentPresentationEvent.DecisionReady(OpponentTensionLevel.CRITICAL))
        assertEquals(OpponentTensionLevel.CRITICAL, engine.state.value.tension)
        assertEquals(
            listOf(
                OpponentSoundCue.HEARTBEAT_TENSE_START,
                OpponentSoundCue.HEARTBEAT_STOP,
                OpponentSoundCue.HEARTBEAT_CRITICAL_START,
            ),
            sound.cues,
        )
    }

    @Test
    fun moveStopsHeartbeatBeforeStoneCueAndReturnsBoardToCalm() {
        val sound = RecordingSoundOutput()
        val engine = OpponentPresentationEngine(sound)
        engine.accept(OpponentPresentationEvent.DecisionReady(OpponentTensionLevel.CRITICAL))
        sound.cues.clear()

        engine.accept(OpponentPresentationEvent.MovePlaced)

        assertEquals(OpponentTensionLevel.CALM, engine.state.value.tension)
        assertEquals(
            listOf(OpponentSoundCue.HEARTBEAT_STOP, OpponentSoundCue.STONE_PLACED),
            sound.cues,
        )
    }

    @Test
    fun firstClearAndConquestTakePriorityOverOrdinaryResultSound() {
        val firstClearSound = RecordingSoundOutput()
        val firstClearEngine = OpponentPresentationEngine(firstClearSound)
        firstClearEngine.accept(
            OpponentMatchResult(
                outcome = OpponentMatchOutcome.WIN,
                achievement = OpponentAchievement.FIRST_CLEAR,
            ),
        )
        assertEquals(listOf(OpponentSoundCue.FIRST_CLEAR), firstClearSound.cues)

        val conquestSound = RecordingSoundOutput()
        val conquestEngine = OpponentPresentationEngine(conquestSound)
        conquestEngine.accept(
            OpponentMatchResult(
                outcome = OpponentMatchOutcome.WIN,
                achievement = OpponentAchievement.PACK_COMPLETE,
            ),
        )
        assertEquals(listOf(OpponentSoundCue.PACK_COMPLETE), conquestSound.cues)
    }

    @Test
    fun milestoneBeatsOrdinaryLevelClearSound() {
        val sound = RecordingSoundOutput()
        val engine = OpponentPresentationEngine(sound)

        engine.accept(
            OpponentMatchResult(
                outcome = OpponentMatchOutcome.WIN,
                achievement = OpponentAchievement.MILESTONE,
                winHighlight = OpponentWinHighlight.COMEBACK,
            ),
        )

        assertEquals(listOf(OpponentSoundCue.MILESTONE_UNLOCKED), sound.cues)
    }

    @Test
    fun comebackAndClutchGetDistinctResultCuesWhenNotFirstClear() {
        val comebackSound = RecordingSoundOutput()
        OpponentPresentationEngine(comebackSound).accept(
            OpponentMatchResult(
                outcome = OpponentMatchOutcome.WIN,
                winHighlight = OpponentWinHighlight.COMEBACK,
            ),
        )
        assertEquals(listOf(OpponentSoundCue.COMEBACK_WIN), comebackSound.cues)

        val clutchSound = RecordingSoundOutput()
        OpponentPresentationEngine(clutchSound).accept(
            OpponentMatchResult(
                outcome = OpponentMatchOutcome.WIN,
                winHighlight = OpponentWinHighlight.CLUTCH,
            ),
        )
        assertEquals(listOf(OpponentSoundCue.CLUTCH_WIN), clutchSound.cues)
    }

    @Test
    fun boardEffectStrengthTracksTensionWithoutLeakingRenderingIntoEngine() {
        val engine = OpponentPresentationEngine(RecordingSoundOutput())
        val calm = engine.state.value.boardEffect
        engine.accept(OpponentPresentationEvent.DecisionReady(OpponentTensionLevel.TENSE))
        val tense = engine.state.value.boardEffect
        engine.accept(OpponentPresentationEvent.DecisionReady(OpponentTensionLevel.CRITICAL))
        val critical = engine.state.value.boardEffect

        assertEquals(0f, calm.pulseAmplitude)
        assertTrue(tense.pulseAmplitude > calm.pulseAmplitude)
        assertTrue(critical.pulseAmplitude > tense.pulseAmplitude)
        assertTrue(critical.alpha < tense.alpha)
    }

    private class RecordingSoundOutput : OpponentSoundOutput {
        val cues = mutableListOf<OpponentSoundCue>()
        override fun emit(cue: OpponentSoundCue) {
            cues += cue
        }
    }
}
