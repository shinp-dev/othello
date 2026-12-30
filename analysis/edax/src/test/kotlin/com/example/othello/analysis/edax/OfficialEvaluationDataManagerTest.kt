package com.example.othello.analysis.edax

import java.io.File
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test

class OfficialEvaluationDataManagerTest {
    @Test
    fun reviewReusesOfficialDataWithoutNetworkAndKeepsCustomOverrides() = runBlocking<Unit> {
        val directory = Files.createTempDirectory("shared-eval").toFile()
        try {
            val installer = FakeInstaller()
            val manager = OfficialEvaluationDataManager(directory, MemoryMetadataStore(), installer)
            val match = manager.prepare()
            val official = assertNotNull(manager.current()).analysisFile()
            val custom = ImportedAnalysisFile("my.dat", "/custom", 10, "custom", 10)
            val book = ImportedAnalysisFile("my.book", "/book", 50, "book", 11)
            val defaults = EdaxCommonDataStatus(true, "4.6", null, book, official)
            assertEquals(match.appPrivatePath, defaults.evaluationData?.appPrivatePath)
            assertEquals(match.identitySha256, defaults.evaluationData?.sha256)
            assertEquals(custom, defaults.copy(reviewOverride = custom).evaluationData)
            assertEquals(book, defaults.openingBook)
            assertNull(defaults.copy(officialEvaluation = null).evaluationData)
            assertEquals(1, installer.downloadCalls)
            assertEquals(match, manager.current())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun restartReusesTheWorkingOfficialFileEvenOffline() = runBlocking<Unit> {
        val directory = Files.createTempDirectory("shared-eval-restart").toFile()
        try {
            val metadata = MemoryMetadataStore()
            val original = OfficialEvaluationDataManager(directory, metadata, FakeInstaller()).prepare()
            val installer = FakeInstaller(failFirstDownload = true)
            val offline = OfficialEvaluationDataManager(directory, metadata, installer)
            assertEquals(original, offline.prepare())
            assertEquals(0, installer.downloadCalls)
            assertEquals(original, offline.current())
            assertEquals("valid evaluation", File(original.appPrivatePath).readText())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun truncatedEvaluationIsFetchedAgainAndReused() = runBlocking<Unit> {
        val directory = Files.createTempDirectory("shared-eval-truncated").toFile()
        try {
            val metadata = MemoryMetadataStore()
            val installer = FakeInstaller()
            val original = OfficialEvaluationDataManager(directory, metadata, installer).prepare()
            val file = File(original.appPrivatePath)
            file.writeText("truncated")

            val restarted = OfficialEvaluationDataManager(directory, metadata, installer)
            assertNull(restarted.current())
            assertNull(metadata.read())
            assertEquals(original, restarted.prepare())
            assertEquals("valid evaluation", file.readText())
            assertEquals(original, restarted.prepare())
            assertEquals(2, installer.downloadCalls)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun failedOfficialPreparationLeavesExistingStudyAndUserFilesUntouched() = runBlocking<Unit> {
        val root = Files.createTempDirectory("official-eval-preserve").toFile()
        try {
            val study = File(root, "analysis/edax/eval.dat").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("existing study eval")
            }
            val userData = File(root, "saved-record.json").apply { writeText("existing record") }
            val opponent = File(root, "analysis/edax/standard/v1").apply { mkdirs() }
            val previous = File(opponent, "existing-eval.dat").apply { writeText("keep existing bytes") }
            val manager = OfficialEvaluationDataManager(
                opponent, MemoryMetadataStore(), FakeInstaller(failFirstDownload = true),
            )

            assertFails { manager.prepare() }

            assertEquals("existing study eval", study.readText())
            assertEquals("existing record", userData.readText())
            assertEquals("keep existing bytes", previous.readText())
            assertEquals(listOf("existing-eval.dat"), opponent.listFiles()!!.map { it.name })
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun preparesIntoOfficialDirectoryAndReusesTheInstalledAsset() = runBlocking<Unit> {
        val directory = Files.createTempDirectory("official-eval-test").toFile()
        try {
            val metadata = MemoryMetadataStore()
            val installer = FakeInstaller()
            val manager = OfficialEvaluationDataManager(directory, metadata, installer)

            val prepared = manager.prepare()
            val preparedAgain = manager.prepare()

            assertTrue(File(prepared.appPrivatePath).toPath().startsWith(directory.toPath()))
            assertTrue(File(prepared.appPrivatePath).name.startsWith("eval-v4.4-"))
            assertEquals(prepared, preparedAgain)
            assertEquals(1, installer.downloadCalls)
            assertNotNull(manager.current())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun failedPreparationCanBeRetried() = runBlocking<Unit> {
        val directory = Files.createTempDirectory("official-eval-retry").toFile()
        try {
            val installer = FakeInstaller(failFirstDownload = true)
            val manager = OfficialEvaluationDataManager(directory, MemoryMetadataStore(), installer)

            assertFails { manager.prepare() }
            assertNull(manager.current())
            assertNotNull(manager.prepare())
            assertEquals(2, installer.downloadCalls)
        } finally {
            directory.deleteRecursively()
        }
    }

    private class MemoryMetadataStore : OfficialEvaluationMetadataStore {
        private var metadata: OfficialEvaluationMetadata? = null
        override fun read(): OfficialEvaluationMetadata? = metadata
        override fun write(metadata: OfficialEvaluationMetadata) { this.metadata = metadata }
        override fun clear() { metadata = null }
    }

    private class FakeInstaller(
        private val failFirstDownload: Boolean = false,
    ) : OfficialEvaluationInstaller {
        override val nativeAvailable = true
        var downloadCalls = 0

        override fun download(destination: File) {
            downloadCalls++
            if (failFirstDownload && downloadCalls == 1) error("offline")
            destination.writeText("archive")
        }

        override fun extract(archive: File, destination: File, maximumBytes: Long) {
            destination.writeText("valid evaluation")
        }

        override fun validate(path: String): String? = null
    }
}
