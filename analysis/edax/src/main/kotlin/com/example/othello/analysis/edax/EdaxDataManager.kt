package com.example.othello.analysis.edax

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.OpenableColumns
import com.example.othello.analysis.api.AnalysisAsset
import com.example.othello.analysis.api.AnalysisSettings
import com.example.othello.analysis.api.BookSource
import com.example.othello.analysis.api.EvaluationDataSource
import com.example.othello.analysis.api.OfficialEvaluationAsset
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class ImportedAnalysisFile(
    val fileName: String,
    val appPrivatePath: String,
    val sizeBytes: Long,
    val sha256: String,
    val importedAtEpochMillis: Long,
)

data class EdaxCommonDataStatus(
    val nativeAvailable: Boolean,
    val nativeVersion: String?,
    val reviewOverride: ImportedAnalysisFile?,
    val openingBook: ImportedAnalysisFile?,
    val officialEvaluation: ImportedAnalysisFile?,
    val importedEvaluations: List<ImportedAnalysisFile> = emptyList(),
) {
    val evaluationData: ImportedAnalysisFile? get() = reviewOverride ?: officialEvaluation
}

internal fun OfficialEvaluationAsset.analysisFile(): ImportedAnalysisFile {
    val file = File(appPrivatePath)
    return ImportedAnalysisFile(
        "Edax v${EdaxReleaseConstants.EVALUATION_DATA_VERSION} eval.dat",
        appPrivatePath, file.length(), identitySha256, file.lastModified(),
    )
}

internal const val EDAX_PREFERENCES = "edax-analysis"

/** Keep existing review imports and opening books independent of the official match data. */
class EdaxDataManager(context: Context) {
    private val appContext = context.applicationContext
    private val official = OfficialEvaluationDataManager(appContext)
    private val preferences = appContext.getSharedPreferences(EDAX_PREFERENCES, Context.MODE_PRIVATE)
    private val storageDirectory = File(appContext.filesDir, "analysis/edax/slots/default").apply { mkdirs() }

    private fun imports() = ReviewImports(storageDirectory, preferences.all)

    fun commonDataStatus(officialOnly: Boolean = false): EdaxCommonDataStatus {
        val imports = if (officialOnly) null else imports()
        return EdaxCommonDataStatus(
            nativeAvailable = NativeEdax.available,
            nativeVersion = NativeEdax.version,
            reviewOverride = imports?.selected,
            officialEvaluation = official.current()?.analysisFile(),
            openingBook = imports?.openingBook,
            importedEvaluations = imports?.evaluations.orEmpty(),
        )
    }

    fun analysisSettings(settings: ReviewAnalysisSettings, officialOnly: Boolean = false): AnalysisSettings {
        val current = commonDataStatus(officialOnly)
        return AnalysisSettings(
            level = settings.level,
            timePerCandidateMs = settings.timePerCandidateMs,
            evaluationData = current.evaluationData?.let {
                EvaluationDataSource.Imported(AnalysisAsset(it.appPrivatePath, it.sha256))
            } ?: EvaluationDataSource.None,
            bookSource = current.openingBook?.let {
                BookSource.ImportedBook(AnalysisAsset(it.appPrivatePath, it.sha256))
            } ?: BookSource.None,
        )
    }

    suspend fun importEvaluationData(uri: Uri): ImportedAnalysisFile =
        import(
            uri, ReviewImports.EVALUATION, EdaxReleaseConstants.MAX_EVALUATION_BYTES,
            "dat", NativeEdax::validateEvaluationData,
        )

    suspend fun importOpeningBook(uri: Uri): ImportedAnalysisFile =
        import(uri, ReviewImports.BOOK, BOOK_MAX_BYTES, "book", NativeEdax::validateBook)

    /** null selects the official file without deleting any review data. */
    fun selectEvaluationData(sha256: String?): Boolean = synchronized(importLock) {
        if (sha256 == null) {
            if (official.current() == null) return false
        } else if (imports().evaluations.none { it.sha256 == sha256 }) return false
        preferences.edit().putString(ReviewImports.SELECTED, sha256.orEmpty()).apply()
        true
    }

    fun deleteEvaluationData() {
        synchronized(importLock) {
            val current = imports()
            val selected = current.selected ?: return
            preferences.edit()
                .clearMetadata(current.prefixFor(selected.sha256))
                .putString(ReviewImports.SELECTED, "")
                .apply()
            File(selected.appPrivatePath).delete()
        }
    }

    fun deleteOpeningBook() {
        synchronized(importLock) {
            val book = imports().openingBook ?: return
            preferences.edit().clearMetadata(ReviewImports.BOOK).apply()
            File(book.appPrivatePath).delete()
        }
    }

    private suspend fun import(
        uri: Uri,
        prefix: String,
        maximumBytes: Long,
        extension: String,
        validate: (String) -> String?,
    ): ImportedAnalysisFile = withContext(Dispatchers.IO) {
        require(NativeEdax.available) { "Edax native libraryを利用できません" }
        val displayName = queryDisplayName(uri).take(120)
        val temporary = File.createTempFile(".$prefix-", ".tmp", storageDirectory)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var copied = 0L
            requireNotNull(appContext.contentResolver.openInputStream(uri)) { "選択したファイルを開けません" }.use { input ->
                FileOutputStream(temporary).buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        require(copied <= maximumBytes) { "ファイルが上限サイズを超えています" }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                }
            }
            require(copied > 0) { "空のファイルはインポートできません" }
            validate(temporary.absolutePath)?.let { error(it) }
            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            val destination = File(storageDirectory, "$prefix-$sha256.$extension")
            val imported = ImportedAnalysisFile(displayName, destination.absolutePath, copied, sha256, System.currentTimeMillis())
            val jobContext = currentCoroutineContext()
            synchronized(importLock) {
                jobContext.ensureActive()
                val current = imports()
                // A failed move must not replace the active selection. Both files live in the same directory.
                Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                if (prefix == ReviewImports.EVALUATION) {
                    preferences.edit()
                        .writeMetadata(current.prefixFor(sha256), imported)
                        .putString(ReviewImports.SELECTED, sha256)
                        .apply()
                } else {
                    preferences.edit().writeMetadata(ReviewImports.BOOK, imported).apply()
                    current.openingBook?.appPrivatePath?.takeIf { it != imported.appPrivatePath }?.let { File(it).delete() }
                }
            }
            imported
        } finally {
            temporary.delete()
        }
    }

    private fun SharedPreferences.Editor.clearMetadata(prefix: String) =
        remove("$prefix.name")
            .remove("$prefix.path")
            .remove("$prefix.size")
            .remove("$prefix.sha256")
            .remove("$prefix.importedAt")

    private fun SharedPreferences.Editor.writeMetadata(prefix: String, metadata: ImportedAnalysisFile) =
        putString("$prefix.name", metadata.fileName)
            .putString("$prefix.path", metadata.appPrivatePath)
            .putLong("$prefix.size", metadata.sizeBytes)
            .putString("$prefix.sha256", metadata.sha256)
            .putLong("$prefix.importedAt", metadata.importedAtEpochMillis)

    private fun queryDisplayName(uri: Uri): String {
        val projection = arrayOf(OpenableColumns.DISPLAY_NAME)
        return appContext.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }?.takeIf { it.isNotBlank() } ?: "imported-file"
    }

    private companion object {
        // The same private files can be opened by more than one screen or activity instance.
        val importLock = Any()
        const val BOOK_MAX_BYTES = 256L * 1024L * 1024L
    }
}
