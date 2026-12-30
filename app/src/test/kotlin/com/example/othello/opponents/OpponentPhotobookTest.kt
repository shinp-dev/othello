package com.example.othello.opponents

import com.example.othello.opponents.catalog.InstalledOpponentPack
import com.example.othello.opponents.catalog.OpponentPackSnapshot
import com.example.othello.opponents.catalog.PlayerKey
import com.example.othello.opponents.catalog.animalPack
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class OpponentPhotobookTest {
    @Test fun pagesUseVisiblePackAndPlayerOrderWithUniqueIdsAcrossPacks() {
        val now = Instant.parse("2026-01-01T00:00:00Z")
        val base = animalPack()
        val players = base.players.take(2)
        fun installed(id: String, order: Int, until: Instant? = null) = InstalledOpponentPack(
            base.copy(id = id, players = players, home = base.home.copy(order = order), availableUntil = until),
            File(id),
        )
        val snapshot = OpponentPackSnapshot(listOf(
            installed("new", 4), installed("expired", 3, now), installed("older", 1),
        ))
        val pages = snapshot.photobookPages(now)
        assertEquals(listOf("older.chick", "older.rabbit", "new.chick", "new.rabbit"), pages.map { it.id })
        assertEquals(PlayerKey("new", "rabbit"), pages.last().key)
        assertEquals(players.last().ai, pages.last().player.ai)
    }

    @Test fun updatedManifestsOverrideBundledPhotos() {
        val original = animalPack()
        val pack = InstalledOpponentPack(original, File("fixture"))
        val player = original.players.first()
        val page = PhotobookPage(pack, player)
        assertEquals("file:///android_asset/opponent-portraits/animal/chick.webp", page.bundledPhoto)
        val updated = pack.copy(definition = original.copy(version = 2))
        assertNull(PhotobookPage(updated, player).bundledPhoto)
    }
}
