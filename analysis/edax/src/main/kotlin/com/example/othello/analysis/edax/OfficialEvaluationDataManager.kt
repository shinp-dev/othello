package com.example.othello.analysis.edax

import android.content.Context
import android.content.SharedPreferences
import com.example.othello.analysis.api.OfficialEvaluationAsset
import com.example.othello.analysis.edax.EdaxReleaseConstants.MAX_EVALUATION_BYTES
import java.io.File
import java.io.FileInputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val OFFICIAL_EVALUATION_PREFERENCES = "standard-ai-evaluation"
private const val OFFICIAL_EVALUATION_DIRECTORY = "analysis/edax/standard/v1"

/** Verified official data for matches and, unless overridden, for analysis. */
class OfficialEvaluationDataManager internal constructor(
    private val storageDirectory: File,
    private val metadataStore: OfficialEvaluationMetadataStore,
    private val installer: OfficialEvaluationInstaller,
) {
    constructor(context: Context) : this(
        storageDirectory = File(context.applicationContext.filesDir, OFFICIAL_EVALUATION_DIRECTORY),
        metadataStore = SharedPreferencesOfficialEvaluationMetadata(
            context.applicationContext.getSharedPreferences(OFFICIAL_EVALUATION_PREFERENCES, Context.MODE_PRIVATE),
        ),
        installer = ProductionOfficialEvaluationInstaller,
    )

    val nativeAvailable: Boolean get() = installer.nativeAvailable

    fun current(): OfficialEvaluationAsset? {
        val metadata = metadataStore.read() ?: return null
        val file = File(metadata.path)
        val safePath = file.toPath().normalize().startsWith(storageDirectory.toPath().normalize())
        if (!safePath || !file.isFile || metadata.sizeBytes !in 1..MAX_EVALUATION_BYTES ||
            file.length() != metadata.sizeBytes ||
            metadata.version != EdaxReleaseConstants.EVALUATION_DATA_VERSION || !SHA256.matches(metadata.sha256)
        ) {
            metadataStore.clear()
            return null
        }
        return OfficialEvaluationAsset(file.absolutePath, metadata.sha256)
    }

    // Startup and review share one verified file, even across manager instances.
    suspend fun prepare(): OfficialEvaluationAsset = installMutex.withLock {
        withContext(Dispatchers.IO) { current() ?: downloadAndValidate() }
    }

    private fun downloadAndValidate(): OfficialEvaluationAsset {
        require(installer.nativeAvailable) { "Edax native library is unavailable" }
        storageDirectory.mkdirs()
        val archive = File.createTempFile(".official-eval-", ".7z", storageDirectory)
        val extracted = File.createTempFile(".official-eval-", ".dat", storageDirectory)
        try {
            installer.download(archive)
            installer.extract(archive, extracted, MAX_EVALUATION_BYTES)
            require(extracted.isFile && extracted.length() in 1..MAX_EVALUATION_BYTES) {
                "Official evaluation data has an invalid size"
            }
            installer.validate(extracted.absolutePath)?.let { error(it) }
            val sha256 = sha256(extracted)
            val destination = File(
                storageDirectory,
                "eval-v${EdaxReleaseConstants.EVALUATION_DATA_VERSION}-$sha256.dat",
            )
            runCatching {
                Files.move(
                    extracted.toPath(),
                    destination.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            }.getOrElse {
                Files.move(extracted.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            metadataStore.write(
                OfficialEvaluationMetadata(
                    path = destination.absolutePath,
                    sizeBytes = destination.length(),
                    sha256 = sha256,
                    version = EdaxReleaseConstants.EVALUATION_DATA_VERSION,
                ),
            )
            return OfficialEvaluationAsset(destination.absolutePath, sha256)
        } finally {
            archive.delete()
            extracted.delete()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        val installMutex = Mutex()
        val SHA256 = Regex("[0-9a-f]{64}")
    }
}

internal data class OfficialEvaluationMetadata(
    val path: String,
    val sizeBytes: Long,
    val sha256: String,
    val version: String,
)

internal interface OfficialEvaluationMetadataStore {
    fun read(): OfficialEvaluationMetadata?
    fun write(metadata: OfficialEvaluationMetadata)
    fun clear()
}

private class SharedPreferencesOfficialEvaluationMetadata(
    private val preferences: SharedPreferences,
) : OfficialEvaluationMetadataStore {
    override fun read(): OfficialEvaluationMetadata? {
        val path = preferences.getString("path", null) ?: return null
        val sha256 = preferences.getString("sha256", null) ?: return null
        val version = preferences.getString("version", null) ?: return null
        return OfficialEvaluationMetadata(path, preferences.getLong("size", -1L), sha256, version)
    }

    override fun write(metadata: OfficialEvaluationMetadata) {
        preferences.edit()
            .putString("path", metadata.path)
            .putLong("size", metadata.sizeBytes)
            .putString("sha256", metadata.sha256)
            .putString("version", metadata.version)
            .apply()
    }

    override fun clear() {
        preferences.edit().clear().apply()
    }
}

internal interface OfficialEvaluationInstaller {
    val nativeAvailable: Boolean
    fun download(destination: File)
    fun extract(archive: File, destination: File, maximumBytes: Long)
    fun validate(path: String): String?
}

private object ProductionOfficialEvaluationInstaller : OfficialEvaluationInstaller {
    override val nativeAvailable: Boolean get() = NativeEdax.available
    override fun download(destination: File) = OfficialEvalDownloader.download(destination)
    override fun extract(archive: File, destination: File, maximumBytes: Long) =
        EdaxEvalArchiveExtractor.extract(archive, destination, maximumBytes)
    override fun validate(path: String): String? = NativeEdax.validateEvaluationData(path)
}
