package com.example.othello.opponents.match

import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class OpponentArchitectureContractTest {
    private val matchScreen = File("src/main/kotlin/com/example/othello/opponents/match/OpponentMatchScreen.kt").readText()
    private val opponentProvider = File(
        "../analysis/edax/src/main/kotlin/com/example/othello/analysis/edax/ProductionOpponentCandidateProvider.kt",
    ).readText()
    private val opponentApi = File(
        "../analysis/api/src/main/kotlin/com/example/othello/analysis/api/OpponentAi.kt",
    ).readText()
    @Test
    fun aiScreenOnlyConsumesBootstrapReadinessAndDelegatesExplicitRetry() {
        assertTrue("evaluation: OfficialEvaluationAsset?" in matchScreen)
        assertTrue("onClick = onUpdate" in matchScreen)
        assertFalse("OfficialEvaluationDataManager" in matchScreen)
        assertFalse("AppContentLoader" in matchScreen)
        assertFalse("preparation.prepare()" in matchScreen)
    }

    @Test
    fun opponentConfigurationFeedsTheEngineWithoutAnOpeningBook() {
        assertTrue("config = player.ai" in matchScreen)
        assertTrue("bookPath = null" in opponentProvider)
        assertTrue("level = edaxLevel" in opponentProvider)
        assertTrue("evaluationDataPath = evaluationData.appPrivatePath" in opponentProvider)
        assertTrue("candidateProvider.evaluate" in opponentApi)
    }
}
