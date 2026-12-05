package com.example.othello

import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class RetiredDeepOnlineFeaturesTest {
    private val source = File("src/main/kotlin/com/example/othello")

    @Test
    fun retiredDeepRoutesAndAutomaticSessionRecoveryAreAbsent() {
        assertFalse(AppDestination.entries.any { it.name in setOf("ONLINE_RECORDS", "RESEARCH_SETTINGS", "RESEARCH_INFO") })
        listOf("MainActivity.kt", "TopLevelScreens.kt", "OnlineSessionViewModel.kt").forEach { file ->
            val code = source.resolve(file).readText()
            listOf("OnlineRecordsScreen", "ResearchSettingsScreen", "ResearchInfoScreen", "restoreActiveAssignment", "WebRtcMatchCoordinator")
                .forEach { retired -> assertFalse(retired in code, "$retired still referenced in $file") }
        }
    }

    @Test
    fun independentPeoplePlayAndItsLocalRecordPersistenceAreStillWired() {
        val modeRoutes = source.resolve("StandardModeNavigation.kt").readText()
        assertTrue("AuthenticatedModeDestination.PEOPLE_MATCH -> PeoplePlayLobbyScreen(" in modeRoutes)
        assertTrue("AuthenticatedModeDestination.PEOPLE_ROOM -> PeoplePlayRoomScreen(" in modeRoutes)
        assertTrue("peoplePlaySession?.joinRoom(" in modeRoutes)
        val session = source.resolve("OnlineSessionViewModel.kt").readText()
        assertTrue("PeoplePlaySessionOwner(" in session)
        assertTrue("accessToken = supabase.authGateway::currentAccessToken" in session)
        assertTrue("persistence = app.localGameRecordPersistence.coordinator" in session)
        assertTrue("peoplePlaySession?.closeForSignOut()" in session)
        assertTrue("LocalRecordType.PEOPLE_PLAY" in source.resolve("BetaScreens.kt").readText())
    }
}
