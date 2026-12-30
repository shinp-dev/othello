package com.example.othello.opponents

import com.example.othello.opponents.catalog.OpponentUnlockCelebration
import com.example.othello.opponents.catalog.animalPack
import kotlin.test.*
import org.junit.Test

class OpponentProgressStoreTest {
    private val pack = animalPack()
    private val chick = pack.players.first()
    private val rabbit = pack.players[1]

    @Test fun directWinAgainstAnyPlayerIsRecordedEvenBeforeItsFormerPrerequisites() {
        val store = OpponentProgressStore(MemoryPreferences())
        assertNotEquals(OpponentAchievement.NONE, store.recordResult(pack, rabbit, humanWon = true, undoUsed = false))
        val won = store.progress(pack)
        assertFalse(won.isCleared(chick))
        assertTrue(won.isCleared(rabbit))
        assertTrue(rabbit.id in won.unlockedPlayerIds)
    }

    @Test fun undoLossAndUnknownPlayerNeverGrantProgress() {
        val store = OpponentProgressStore(MemoryPreferences())
        assertEquals(OpponentAchievement.NONE, store.recordResult(pack, chick, true, true))
        assertEquals(OpponentAchievement.NONE, store.recordResult(pack, chick, false, false))
        assertEquals(OpponentAchievement.NONE, store.recordResult(pack, chick.copy(id = "missing"), true, false))
        assertTrue(store.progress(pack).clearedPlayerIds.isEmpty())
    }

    @Test fun packCompletionTakesPrecedenceOverMilestoneAndFirstClear() {
        val store = OpponentProgressStore(MemoryPreferences())
        val ordinary = chick.copy(unlockCelebration = OpponentUnlockCelebration.NORMAL)
        val milestone = rabbit.copy(unlockCelebration = OpponentUnlockCelebration.MILESTONE)
        val last = pack.players[2].copy(unlockCelebration = OpponentUnlockCelebration.MILESTONE)
        val selected = pack.copy(players = listOf(ordinary, milestone, last))
        assertEquals(OpponentAchievement.FIRST_CLEAR, store.recordResult(selected, ordinary, true, false))
        assertEquals(OpponentAchievement.MILESTONE, store.recordResult(selected, milestone, true, false))
        assertEquals(OpponentAchievement.PACK_COMPLETE, store.recordResult(selected, last, true, false))
    }

    @Test fun firstClearIsReportedOnlyOnceAcrossRestarts() {
        val preferences = MemoryPreferences()
        val single = pack.copy(players = listOf(chick))
        assertEquals(OpponentAchievement.PACK_COMPLETE, OpponentProgressStore(preferences).recordResult(single, chick, true, false))
        assertEquals(OpponentAchievement.NONE, OpponentProgressStore(preferences).recordResult(single, chick, true, false))
    }

    @Test fun mergesAllFormatsOnceWithoutChangingOldPreferencesOrCopyingAccountData() {
        val original = mapOf(
            "first.cleared" to "1,2,bad,99",
            "first.highest_unlocked" to 5,
            "second.pack.animal.v2" to """{"cleared":["elephant"],"unlocked":["wild-elephant"]}""",
            "third.pack.animal.v2" to """{"cleared":["wild-koala"],"unlocked":["retired"]}""",
            "second.pack.other.v2" to """{"cleared":["koala"],"unlocked":[]}""",
            "fourth.pack.animal.v2" to "broken",
        )
        val prefs = MemoryPreferences().apply { values.putAll(original) }
        val store = OpponentProgressStore(prefs)
        val progress = store.progress(pack)
        assertEquals(setOf("chick", "rabbit", "elephant", "wild-koala"), progress.clearedPlayerIds)
        assertTrue(progress.unlockedPlayerIds.containsAll(LegacyAnimalPlayerIds.take(5)))
        assertTrue("wild-elephant" in progress.unlockedPlayerIds)
        assertTrue("retired" in progress.unlockedPlayerIds)
        assertEquals(original, prefs.values.filterKeys { it in original })
        val imported = prefs.values.filterKeys { it !in original }.entries.single()
        assertEquals("device.pack.animal.v3", imported.key)
        assertFalse("second" in imported.value.toString())
        prefs.values["first.cleared"] = "1,2,3,4,5,6,7,8"
        assertFalse(OpponentProgressStore(prefs).progress(pack).conquered)
        // A pack added back after migration should still find its old progress.
        assertEquals(setOf("koala"), store.progress(pack.copy(id = "other")).clearedPlayerIds)
    }

    @Test fun olderLevelNumbersReferToOriginalIdsDespiteReorderingOrRemoval() {
        val prefs = MemoryPreferences().apply { values["user.cleared"] = "1,2,4" }
        val changed = pack.copy(version = 2, players = pack.players.reversed().filterNot { it.id == chick.id })
        val store = OpponentProgressStore(prefs)
        val progress = store.progress(changed)
        assertEquals(setOf("chick", "rabbit", "elephant"), progress.clearedPlayerIds)
        assertTrue("wild-chick" in progress.unlockedPlayerIds)
        assertTrue(store.progress(pack.copy(version = 3)).isCleared(chick))
    }

    @Test fun branchesAndConquestArePackLocalEvenWithMatchingPlayerIds() {
        val final = pack.players[2].copy(requires = setOf(chick.id, rabbit.id))
        val branched = pack.copy(id = "branches", players = listOf(chick, rabbit.copy(requires = emptySet()), final))
        val store = OpponentProgressStore(MemoryPreferences())
        store.recordResult(branched, chick, true, false)
        assertFalse(final.id in store.progress(branched).unlockedPlayerIds)
        store.recordResult(branched, rabbit, true, false)
        assertTrue(final.id in store.progress(branched).unlockedPlayerIds)
        assertEquals(OpponentAchievement.PACK_COMPLETE, store.recordResult(branched, final, true, false))
        assertTrue(store.progress(branched).conquered)
        assertTrue(store.progress(pack).clearedPlayerIds.isEmpty())
    }

    private class MemoryPreferences : OpponentProgressPreferences {
        val values = mutableMapOf<String, Any>()
        override fun all(): Map<String, *> = values
        override fun getString(key: String) = values[key] as? String
        override fun putString(key: String, value: String) { values[key] = value }
    }
}
