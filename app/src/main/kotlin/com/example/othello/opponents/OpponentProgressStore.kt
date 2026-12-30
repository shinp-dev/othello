package com.example.othello.opponents

import android.content.Context
import android.content.SharedPreferences
import com.example.othello.opponents.catalog.OpponentPack
import com.example.othello.opponents.catalog.OpponentUnlockCelebration
import com.example.othello.opponents.catalog.Player
import com.example.othello.opponents.catalog.validateOpponentId
import kotlinx.serialization.json.*

/** Unlocks remain achievements. They never gate a page or a match. */
internal data class OpponentProgress(
    val pack: OpponentPack,
    val clearedPlayerIds: Set<String> = emptySet(),
    val unlockedPlayerIds: Set<String> = emptySet(),
) {
    fun isCleared(player: Player): Boolean = player.id in clearedPlayerIds
    val conquered: Boolean get() = pack.players.all(::isCleared)

    fun withUnlocks(): OpponentProgress = copy(
        unlockedPlayerIds = unlockedPlayerIds + pack.players.filter { player ->
            isCleared(player) || clearedPlayerIds.containsAll(player.requires)
        }.map { it.id },
    )
}

/** The one achievement earned by this match, in celebration priority order. */
internal enum class OpponentAchievement { NONE, FIRST_CLEAR, MILESTONE, PACK_COMPLETE }

internal class OpponentProgressStore(private val preferences: OpponentProgressPreferences) {
    constructor(context: Context) : this(SharedPreferencesOpponentProgress(
        // Keep the original preference file name across application and UI renames.
        context.applicationContext.getSharedPreferences("standard-ai-progress", Context.MODE_PRIVATE),
    ))

    /** Migrate lazily, including packs that are temporarily absent at upgrade time. */
    @Synchronized
    fun progress(pack: OpponentPack): OpponentProgress {
        val saved = preferences.getString(key(pack))?.let { decode(pack, it) }
        val current = saved ?: migrate(pack)
        val updated = current.withUnlocks()
        if (updated != saved) save(updated)
        return updated
    }

    @Synchronized
    fun recordResult(pack: OpponentPack, player: Player, humanWon: Boolean, undoUsed: Boolean): OpponentAchievement {
        if (!humanWon || undoUsed) return OpponentAchievement.NONE
        val opponent = pack.player(player.id) ?: return OpponentAchievement.NONE
        val current = progress(pack)
        if (current.isCleared(opponent)) return OpponentAchievement.NONE
        val updated = current.copy(clearedPlayerIds = current.clearedPlayerIds + player.id).withUnlocks()
        save(updated)
        return when {
            updated.conquered -> OpponentAchievement.PACK_COMPLETE
            opponent.unlockCelebration == OpponentUnlockCelebration.MILESTONE -> OpponentAchievement.MILESTONE
            else -> OpponentAchievement.FIRST_CLEAR
        }
    }

    private fun key(pack: OpponentPack) = "device.pack.${pack.id}.v3"

    private fun save(progress: OpponentProgress) {
        val json = buildJsonObject {
            put("cleared", JsonArray(progress.clearedPlayerIds.sorted().map(::JsonPrimitive)))
            put("unlocked", JsonArray(progress.unlockedPlayerIds.sorted().map(::JsonPrimitive)))
        }
        preferences.putString(key(progress.pack), json.toString())
    }

    private fun decode(pack: OpponentPack, raw: String): OpponentProgress? {
        val data = runCatching { Json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return null
        fun ids(field: String) = (data[field] as? JsonArray)?.mapNotNull {
            val id = (it as? JsonPrimitive)?.takeIf { value -> value.isString }?.content
            id?.takeIf { value -> runCatching { validateOpponentId(value) }.isSuccess }
        }?.toSet()
        return OpponentProgress(pack, ids("cleared") ?: return null, ids("unlocked") ?: return null)
    }

    private fun migrate(pack: OpponentPack): OpponentProgress {
        val cleared = mutableSetOf<String>()
        val unlocked = mutableSetOf<String>()
        // Merge achievements only. Original values, including temporarily removed players, survive.
        for ((name, value) in preferences.all()) {
            when {
                name.endsWith(".pack.${pack.id}.v2") && value is String -> {
                    val old = decode(pack, value) ?: continue
                    cleared += old.clearedPlayerIds
                    unlocked += old.unlockedPlayerIds
                }
                pack.id != "animal" -> continue
                name.endsWith(".cleared") && value is String -> {
                    val levels = value.split(',').mapNotNull { it.trim().toIntOrNull() }
                        .filter { it in 1..LegacyAnimalPlayerIds.size }
                    levels.forEach { cleared += LegacyAnimalPlayerIds[it - 1] }
                    unlocked += LegacyAnimalPlayerIds.take((levels.maxOrNull() ?: 0) + 1)
                }
                name.endsWith(".highest_unlocked") && value is Int ->
                    unlocked += LegacyAnimalPlayerIds.take(value.coerceIn(1, LegacyAnimalPlayerIds.size))
            }
        }
        return OpponentProgress(pack, cleared, unlocked)
    }
}

/** The pre-pack level numbers are used only when importing existing achievements. */
internal val LegacyAnimalPlayerIds = listOf("chick", "rabbit", "koala", "elephant", "wild-chick", "wild-rabbit", "wild-koala", "wild-elephant")

internal interface OpponentProgressPreferences {
    fun all(): Map<String, *>
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}

private class SharedPreferencesOpponentProgress(private val preferences: SharedPreferences) : OpponentProgressPreferences {
    override fun all(): Map<String, *> = preferences.all
    override fun getString(key: String) = preferences.getString(key, null)
    override fun putString(key: String, value: String) { preferences.edit().putString(key, value).apply() }
}
