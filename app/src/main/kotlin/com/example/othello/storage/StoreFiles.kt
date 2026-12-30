package com.example.othello.storage

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/** The owning store serializes writes. Keep the temporary file on the same filesystem. */
internal fun File.writeStoreText(contents: String) {
    val parent = requireNotNull(parentFile)
    parent.mkdirs()
    val temporary = File(parent, "$name.tmp")
    try {
        temporary.writeText(contents)
        try {
            Files.move(temporary.toPath(), toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temporary.toPath(), toPath(), REPLACE_EXISTING)
        }
    } finally {
        if (temporary.isFile) temporary.delete()
    }
}

/** Never overwrite the original until the rejected lines have been preserved. */
internal fun File.replaceJsonLines(contents: String, corruptLines: List<String>) {
    if (corruptLines.isNotEmpty()) {
        val backup = File.createTempFile("$name.corrupt-", ".jsonl", requireNotNull(parentFile))
        try {
            backup.writeText(corruptLines.joinToString("\n"))
        } catch (failure: Throwable) {
            backup.delete()
            throw failure
        }
    }
    writeStoreText(contents)
}
