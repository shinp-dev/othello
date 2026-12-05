package com.example.othello

import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class StandardModeUiContractTest {
    private val source = File("src/main/kotlin/com/example/othello/StandardModeNavigation.kt").readText().replace("\r\n", "\n")

    @Test
    fun bootstrapGatesStandardHomeFeaturesButNotTheIndependentRealEvent() {
        val route = source.substringAfter("internal fun AuthenticatedModeRoute(")
            .substringBefore("@Composable\ninternal fun StandardHomeScreen(")
        val bootstrapIndex = route.indexOf("else -> StandardBootstrapRoute(")
        assertTrue(bootstrapIndex > route.indexOf("AuthenticatedModeDestination.ADVANCED -> advancedContent"))
        assertTrue(bootstrapIndex > route.indexOf("AuthenticatedModeDestination.MODE_SELECTION -> ModeSelectionScreen"))
        AuthenticatedModeDestination.entries.filter { it.name.startsWith("STANDARD_") && it != AuthenticatedModeDestination.STANDARD_REAL_EVENT }.forEach {
            assertTrue(route.indexOf("AuthenticatedModeDestination.$it ->") > bootstrapIndex)
        }
        assertTrue(route.indexOf("AuthenticatedModeDestination.STANDARD_REAL_EVENT -> StandardRealEventRoute(") < bootstrapIndex)
        assertTrue("preparationState = aiState" in route)
        assertEquals(2, route.split("content = content").size - 1)
        val gate = File("src/main/kotlin/com/example/othello/StandardBootstrapScreen.kt").readText()
        assertTrue("remember(application, userId)" in gate)
        assertFalse("rememberSaveable" in gate)
        assertTrue("is StandardBootstrapState.Ready -> content" in gate)
        assertTrue("BackHandler(onBack = onBack)" in gate)
    }

    @Test
    fun standardRouteIsSeparateFromAdvancedNavigation() {
        assertTrue("AuthenticatedModeDestination.ADVANCED -> advancedContent {" in source)
        assertTrue("destination = AuthenticatedModeDestination.MODE_SELECTION" in source)
        assertFalse("ChanrivaBottomNavigation" in source)
        assertFalse("AppDestination" in source)
    }

    @Test
    fun standardHomePagesReflectVisibleCatalogWithoutHardCodedSlots() {
        val home = File("src/main/kotlin/com/example/othello/StandardPhotobook.kt").readText()
        assertTrue("opponents.visiblePacks()" in home)
        assertTrue("HorizontalPager(" in home)
        assertTrue("key = { packs[it].definition.id }" in home)
        assertTrue("onPackSelected(pack.definition.id)" in home)
        assertTrue("opponentText(definition.title)" in home)
        assertTrue("R.string.standard_home_animals_title" in home)
        assertTrue("R.string.standard_home_king_title" in home)
        assertTrue("R.string.standard_winning_tips_title" in home)
        assertFalse("opponents.pack(" in home)
        assertFalse("onSwitchMode" in home)
    }

    @Test
    fun unfinishedFeaturesShareOneComingSoonComposable() {
        assertEquals(1, source.split("private fun StandardComingSoonScreen(").size - 1)
        assertTrue("R.string.feature_coming_soon" in source)
        assertTrue("R.string.back_to_standard_home" in source)
        assertTrue("AuthenticatedModeDestination.STANDARD_AI -> StandardAiPackRoute(" in source)
        assertTrue("AuthenticatedModeDestination.STANDARD_WINNING_TIPS -> StandardWinningTipsRoute(" in source)
        assertTrue("AuthenticatedModeDestination.STANDARD_GACHA -> StandardGachaRoute(" in source)
        assertTrue("AuthenticatedModeDestination.STANDARD_COLLECTION -> StandardCollectionRoute(" in source)
    }
}
