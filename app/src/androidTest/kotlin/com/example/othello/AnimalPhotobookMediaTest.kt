package com.example.othello

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AnimalPhotobookMediaTest {
    private val root = "https://raw.githubusercontent.com/shinp-dev/chanriva-content/main/opponents/photobook/"

    @Test
    fun sidecarPreservesOrderedUniquePhotosAndDoesNotAffectLegacyCoverSchema() {
        val first = root + "animals/chick-window-v1.webp"
        val second = root + "animals/chick-evening-v2.webp"
        val json = """{"schemaVersion":1,"players":{"chick":["$second","$first","$first"]}}"""
        assertEquals(mapOf("chick" to listOf(second, first)), OpponentPhotobookMedia.parseAnimalIndex(json))
        assertTrue(OpponentPhotobookMedia.parseIndex(json).isEmpty())
        assertTrue(OpponentPhotobookMedia.parseAnimalIndex(json.replace(":1,", ":2,")).isEmpty())
        assertTrue(OpponentPhotobookMedia.parseAnimalIndex("not JSON").isEmpty())
        val cover = root + "covers/animal-v4.webp"
        val legacy = """{"schemaVersion":1,"covers":{"animal":"$cover"}}"""
        assertEquals(mapOf("animal" to cover), OpponentPhotobookMedia.parseIndex(legacy))
        assertTrue(OpponentPhotobookMedia.parseAnimalIndex(legacy).isEmpty())
    }

    @Test
    fun sidecarRejectsForeignOriginsAndOtherSubjects() {
        val first = root + "animals/wild-chick-window-v1.webp"
        val others = listOf(
            root + "animals/rabbit-window-v1.webp",
            root + "animals/wild-chick-window-v1.webp?x=1",
            root + "animals/wild-chick-window-v0.webp",
            root + "covers/wild-chick-window-v1.webp",
            "https://example.org/animals/wild-chick-window-v1.webp",
            root + "animals/../animals/wild-chick-window-v1.webp",
        ).joinToString(",") { "\"\$it\"" }
        val json = """{"schemaVersion":1,"players":{"wild-chick":["$first",$others],"chick":["$first"],"missing":["$first"]}}"""
        assertEquals(mapOf("wild-chick" to listOf(first)), OpponentPhotobookMedia.parseAnimalIndex(json))
    }
}
