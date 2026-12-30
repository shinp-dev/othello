package com.example.othello.opponents.catalog

import com.example.othello.opponents.photobookPages
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.util.zip.ZipFile
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Replay the published catalog offline. Never contact the URLs from the fixture. */
class PublishedCatalogTest {
    private val bundled = File("src/main/assets/opponents")
    private val baselineIndex = File(bundled, "index.json").readText()
    private val baseline = parseOpponentIndex(baselineIndex).associateBy { it.id }

    @Test fun everyPublishedPlayerHasOnePageAndInstalledVersionsAreReused() = replay { root, catalog ->
        val descriptors = parseOpponentIndex(catalog.index())
        val packs = descriptors.map { descriptor ->
            val archive = catalog.archive(descriptor)
            assertEquals("${OPPONENT_INDEX_URL.substringBeforeLast('/')}/dist/${archive.name}", descriptor.url)
            // Compare immutable bytes only for the same release. A newer one may replace it.
            if (baseline[descriptor.id]?.version == descriptor.version) {
                assertContentEquals(archive.readBytes(), File(bundled, archive.name).readBytes(), archive.name)
            }
            readPack(archive, descriptor)
        }
        val installed = repository(root, catalog).prepareForEntry()
        assertTrue(installed.diagnostics.isEmpty(), installed.diagnostics.toString())
        assertPages(packs, installed)
        assertEquals(descriptors, parseOpponentIndex(File(root, "active.json").readText()))
        catalog.downloads.clear()
        val restored = repository(root, catalog).prepareForEntry()
        assertTrue(restored.diagnostics.isEmpty(), restored.diagnostics.toString())
        assertPages(packs, restored)
        assertTrue(catalog.downloads.isEmpty(), "Re-downloaded ${catalog.downloads}")
    }

    @Test fun oneUnavailableReleaseDoesNotHideOtherNewPlayersAndCanRecover() = replay { root, catalog ->
        val descriptors = parseOpponentIndex(catalog.index())
        val packs = descriptors.map { readPack(catalog.archive(it), it) }
        // Prefer a new release, but exercise fallback to a shipped version for an upgrade-only catalog.
        val candidate = descriptors.firstOrNull { it.id !in baseline }
            ?: descriptors.firstOrNull { it.version > baseline.getValue(it.id).version }
        assumeTrue("The catalog has no downloads to interrupt", candidate != null)
        val failed = requireNotNull(candidate)
        val fallback = baseline[failed.id]?.let { readPack(File(bundled, catalog.archive(it).name), it) }
        val available = packs.mapNotNull { if (it.id == failed.id) fallback else it }
        assumeTrue("A partial catalog requires a visible survivor", available.any { it.isVisible(Instant.now()) })
        catalog.unavailable = failed.id
        val partial = repository(root, catalog).prepareForEntry()
        assertEquals(listOf(failed.id), partial.diagnostics.map { it.packId })
        assertPages(available, partial)
        catalog.unavailable = null
        catalog.downloads.clear()
        val recovered = repository(root, catalog).prepareForEntry()
        assertEquals(listOf(failed.id), catalog.downloads)
        assertTrue(recovered.diagnostics.isEmpty(), recovered.diagnostics.toString())
        assertPages(packs, recovered)
    }

    private fun readPack(archive: File, descriptor: OpponentPackDescriptor): OpponentPack = ZipFile(archive).use { zip ->
        val manifest = zip.getInputStream(zip.getEntry("manifest.json")).bufferedReader().use { it.readText() }
        val pack = parseOpponentManifest(manifest)
        assertEquals(descriptor.id, pack.id)
        assertEquals(descriptor.version, pack.version)
        assertEquals(pack.assetPaths + "manifest.json", zip.entries().asSequence().map { it.name }.toSet())
        pack
    }

    private fun assertPages(packs: List<OpponentPack>, snapshot: OpponentPackSnapshot) {
        assertEquals(packs.map { it.id to it.version }, snapshot.packs.map { it.definition.id to it.definition.version })
        val now = Instant.now()
        val expected = packs.filter { it.isVisible(now) }
            .sortedWith(compareBy({ it.home.section.ordinal }, { it.home.order }, { it.id }))
            .flatMap { pack -> pack.players.map { PlayerKey(pack.id, it.id) } }
        val pages = snapshot.photobookPages(now)
        assertEquals(expected, pages.map { it.key })
        assertEquals(expected.size, pages.map { it.id }.distinct().size)
    }

    private fun replay(block: suspend (File, LocalCatalog) -> Unit) = runBlocking {
        val configuredRoot = System.getenv("CHANRIVA_CONTENT_ROOT")?.takeIf { it.isNotBlank() }
        val content = File(configuredRoot ?: "../../chanriva-content")
        assumeTrue(
            "Supply CHANRIVA_CONTENT_ROOT to replay the published catalog",
            configuredRoot != null || content.isDirectory,
        )
        val root = Files.createTempDirectory("published-opponents").toFile()
        try {
            block(root, LocalCatalog(File(content, "opponents")))
        } finally {
            root.deleteRecursively()
        }
    }

    private fun repository(root: File, catalog: LocalCatalog) = OpponentPackRepository(
        root,
        baselineIndex = { baselineIndex },
        baselineArchive = { File(bundled, "${it.id}-v${it.version}.zip").inputStream() },
        transport = catalog,
        // BitmapFactory requires Android. The companion script decodes the images with Pillow.
        validateImage = { require(it.length() > 0) },
    )

    private class LocalCatalog(private val directory: File) : OpponentPackTransport {
        val downloads = mutableListOf<String>()
        var unavailable: String? = null

        override suspend fun index() = File(directory, "index.json").readText()
        fun archive(d: OpponentPackDescriptor) = File(directory, "dist/${d.id}-v${d.version}.zip")
        override suspend fun download(descriptor: OpponentPackDescriptor, destination: File) {
            downloads += descriptor.id
            check(descriptor.id != unavailable) { "Simulated download failure" }
            archive(descriptor).copyTo(destination, overwrite = true)
        }
    }
}
