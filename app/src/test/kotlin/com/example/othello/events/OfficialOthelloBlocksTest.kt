package com.example.othello.events

import java.net.URI
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class OfficialOthelloBlocksTest {
    @Test
    fun officialBlockLinksCoverAllFifteenAssociationBlocks() {
        assertEquals(15, OFFICIAL_OTHELLO_BLOCKS.size)
        assertEquals(15, OFFICIAL_OTHELLO_BLOCKS.map { it.url }.toSet().size)
        assertTrue(
            OFFICIAL_OTHELLO_BLOCKS.all { block ->
                val uri = URI(block.url)
                uri.scheme == "https" && uri.host == "www.othello.gr.jp" && uri.path.isNotBlank()
            },
        )
    }
}
