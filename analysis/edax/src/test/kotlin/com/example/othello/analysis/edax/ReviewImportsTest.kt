package com.example.othello.analysis.edax

import java.io.File
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class ReviewImportsTest {
    private val first = "a".repeat(64)
    private val second = "b".repeat(64)
    private val book = "c".repeat(64)

    @Test
    fun readsPreviousSingleSlotAndKeepsBookWhenSwitchingToOfficialOrAnotherImport() = withDirectory { dir ->
        val data = mutableMapOf<String, Any>()
        data.add(dir, "evaluation", first)
        data.add(dir, "book", book)
        val legacy = ReviewImports(dir, data)
        assertEquals(first, legacy.selected?.sha256)
        assertEquals("evaluation", legacy.prefixFor(first))
        assertEquals(book, legacy.openingBook?.sha256)

        data.add(dir, legacy.prefixFor(second), second)
        data[ReviewImports.SELECTED] = second
        val added = ReviewImports(dir, data)
        assertEquals(second, added.selected?.sha256)
        assertEquals(listOf(first, second), added.evaluations.map { it.sha256 }.sorted())
        assertEquals(book, added.openingBook?.sha256)
        data[ReviewImports.SELECTED] = ""
        val standard = ReviewImports(dir, data)
        assertNull(standard.selected)
        assertEquals(2, standard.evaluations.size)
        assertEquals(book, standard.openingBook?.sha256)
        data[ReviewImports.SELECTED] = first
        assertEquals(first, ReviewImports(dir, data).selected?.sha256)
    }

    @Test
    fun ignoresMissingTruncatedAndMisdirectedImportsWithoutChoosingAnUnrelatedOne() = withDirectory { dir ->
        val data = mutableMapOf<String, Any>()
        val firstFile = data.add(dir, "evaluation", first)
        val secondFile = data.add(dir, "evaluation.$second", second)
        data[ReviewImports.SELECTED] = second
        fun checkFallback() {
            val imports = ReviewImports(dir, data)
            assertNull(imports.selected)
            assertEquals(first, imports.evaluations.single().sha256)
        }

        data["evaluation.$second.path"] = firstFile.absolutePath
        checkFallback()
        data["evaluation.$second.path"] = secondFile.absolutePath
        secondFile.writeText("truncated")
        checkFallback()
        secondFile.delete()
        checkFallback()
    }

    private fun MutableMap<String, Any>.add(dir: File, prefix: String, id: String): File {
        val name = if (prefix == "book") "book-$id.book" else "evaluation-$id.dat"
        val file = File(dir, name).apply { writeText("content") }
        this["$prefix.path"] = file.absolutePath
        this["$prefix.size"] = file.length()
        this["$prefix.sha256"] = id
        return file
    }

    private fun withDirectory(test: (File) -> Unit) {
        val dir = Files.createTempDirectory("review-imports").toFile()
        try {
            test(dir)
        } finally {
            dir.deleteRecursively()
        }
    }
}
