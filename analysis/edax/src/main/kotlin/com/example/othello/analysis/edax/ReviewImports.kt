package com.example.othello.analysis.edax

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption

/** One snapshot of edax-analysis. Old single-file installs remain selected until changed. */
internal class ReviewImports(
    private val directory: File,
    private val metadata: Map<String, *>,
) {
    private val legacyId = metadata["$EVALUATION.sha256"] as? String

    // Keep the old entry in place. New entries use the content hash, not the chosen filename.
    fun prefixFor(sha256: String) = if (sha256 == legacyId) EVALUATION else "$EVALUATION.$sha256"

    val evaluations: List<ImportedAnalysisFile> = metadata.keys.mapNotNull { key ->
        if (!key.startsWith("$EVALUATION.") || !key.endsWith(".sha256")) return@mapNotNull null
        val id = metadata[key] as? String ?: return@mapNotNull null
        val prefix = prefixFor(id)
        if (key != "$prefix.sha256") return@mapNotNull null
        read(prefix, EVALUATION, "dat")
    }.sortedWith(compareByDescending<ImportedAnalysisFile> { it.importedAtEpochMillis }.thenBy { it.sha256 })

    // An explicit empty ID means official, even if a legacy import is still installed.
    private val selectedId = if (SELECTED in metadata) metadata[SELECTED] as? String else legacyId
    val selected = evaluations.firstOrNull { it.sha256 == selectedId }
    val openingBook = read(BOOK, BOOK, "book")

    private fun read(prefix: String, kind: String, extension: String): ImportedAnalysisFile? {
        val id = metadata["$prefix.sha256"] as? String ?: return null
        if (!SHA256.matches(id)) return null
        // A corrupt or stale preference must never let an import delete the official data or another slot.
        val file = File(directory, "$kind-$id.$extension")
        if (file.absolutePath != metadata["$prefix.path"] ||
            !Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS)
        ) return null
        val size = file.length()
        if (size <= 0L || (metadata["$prefix.size"] ?: size) != size) return null
        return ImportedAnalysisFile(
            fileName = metadata["$prefix.name"] as? String ?: file.name,
            appPrivatePath = file.absolutePath,
            sizeBytes = size,
            sha256 = id,
            importedAtEpochMillis = metadata["$prefix.importedAt"] as? Long ?: 0L,
        )
    }

    companion object {
        const val EVALUATION = "evaluation"
        const val BOOK = "book"
        const val SELECTED = "evaluation.selected"
        private val SHA256 = Regex("[0-9a-f]{64}")
    }
}
