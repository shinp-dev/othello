package com.example.othello.study.settings

import kotlin.test.assertEquals
import org.junit.Test

class AnalysisFileSizeTest {
    @Test
    fun subKibibyteBookDoesNotDisplayAsZeroKibibytes() {
        assertEquals("42 B（1 KiB未満）", formatAnalysisFileSize(42L) { "$it B（1 KiB未満）" })
        assertEquals("1023 B", formatAnalysisFileSize(1023L) { "$it B" })
    }

    @Test
    fun evaluationDataUsesReadableMebibytes() {
        assertEquals("13.3 MiB", formatAnalysisFileSize(13_952_436L) { error("Expected MiB") })
        assertEquals("1.0 KiB", formatAnalysisFileSize(1024L) { error("Expected KiB") })
    }
}
