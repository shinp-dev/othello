import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.net.URI
import java.util.jar.JarFile
import java.util.Properties

fun chanrivaGitOutput(vararg arguments: String): String? = runCatching {
    val output = providers.exec {
        commandLine("git", *arguments)
    }.standardOutput.asText.get().trim()
    output.takeIf { it.isNotEmpty() }
}.getOrNull()

val chanrivaGitShortSha = chanrivaGitOutput("rev-parse", "--short=8", "HEAD")
val chanrivaGitDirty = chanrivaGitShortSha?.let {
    chanrivaGitOutput("status", "--porcelain")?.isNotEmpty() == true
}
val chanrivaLocalProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) localFile.inputStream().use(::load)
}
val peoplePlayApiBaseUrl = providers.gradleProperty("peoplePlay.apiBaseUrl")
    .orElse(providers.environmentVariable("PEOPLE_PLAY_API_BASE_URL"))
    .orElse(chanrivaLocalProperties.getProperty("peoplePlay.apiBaseUrl") ?: "")
    .getOrElse("").trim().trimEnd('/')

fun isSecurePeoplePlayApiUrl(value: String): Boolean = runCatching {
    val parsed = URI(value)
    parsed.scheme == "https" && !parsed.host.isNullOrBlank() && parsed.userInfo == null &&
        parsed.query == null && parsed.fragment == null
}.getOrDefault(false)

val validatePeoplePlayApiUrl = tasks.register("validatePeoplePlayApiUrl") {
    group = "verification"
    description = "Fail closed when a release build has no HTTPS People Play Worker URL."
    doLast {
        if (!isSecurePeoplePlayApiUrl(peoplePlayApiBaseUrl)) {
            throw GradleException("Release People Play configuration requires peoplePlay.apiBaseUrl (HTTPS Worker origin).")
        }
    }
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val chanrivaSigningEnvironmentNames = listOf(
    "CHANRIVA_UPLOAD_KEYSTORE_PATH",
    "CHANRIVA_UPLOAD_KEY_ALIAS",
    "CHANRIVA_UPLOAD_STORE_PASSWORD",
    "CHANRIVA_UPLOAD_KEY_PASSWORD",
)
val chanrivaExpectedUploadCertificateSha256 =
    "47:87:8B:52:E9:3A:9C:FD:5F:D9:0C:DE:BF:E3:B6:E4:02:9D:BF:8F:FB:A9:B4:48:14:0B:05:DB:A8:1C:79:DD"
val chanrivaSigningEnvironmentValues = chanrivaSigningEnvironmentNames.associateWith { name ->
    System.getenv(name)?.takeIf { it.isNotEmpty() }
}
val chanrivaMissingSigningEnvironmentNames = chanrivaSigningEnvironmentValues
    .filterValues { it == null }
    .keys
val chanrivaConfiguredSigningEnvironmentCount = chanrivaSigningEnvironmentValues.count { it.value != null }
val chanrivaSigningConfigured = chanrivaConfiguredSigningEnvironmentCount == chanrivaSigningEnvironmentNames.size

if (chanrivaConfiguredSigningEnvironmentCount != 0 && !chanrivaSigningConfigured) {
    throw GradleException(
        "Incomplete CHANRIVA release signing configuration. Missing environment variables: " +
            chanrivaMissingSigningEnvironmentNames.joinToString(", ") +
            ". Set all four CHANRIVA_UPLOAD_* variables or leave all four unset. Secret values are not printed.",
    )
}

android {
    namespace = "com.example.othello"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.shinpstudio.chanriva"
        minSdk = 26
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 5
        versionName = "0.2.1"
        buildConfigField("String", "CHANRIVA_GIT_SHA", "\"${chanrivaGitShortSha ?: "unknown"}\"")
        buildConfigField("boolean", "CHANRIVA_GIT_DIRTY", (chanrivaGitDirty == true).toString())
        buildConfigField("String", "PEOPLE_PLAY_API_BASE_URL", "\"${peoplePlayApiBaseUrl.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }

    val chanrivaUploadSigningConfig = if (chanrivaSigningConfigured) {
        signingConfigs.create("chanrivaUpload") {
            storeFile = project.file(chanrivaSigningEnvironmentValues["CHANRIVA_UPLOAD_KEYSTORE_PATH"]!!)
            storePassword = chanrivaSigningEnvironmentValues["CHANRIVA_UPLOAD_STORE_PASSWORD"]
            keyAlias = chanrivaSigningEnvironmentValues["CHANRIVA_UPLOAD_KEY_ALIAS"]
            keyPassword = chanrivaSigningEnvironmentValues["CHANRIVA_UPLOAD_KEY_PASSWORD"]
        }
    } else {
        null
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".opponentpreview"
            versionNameSuffix = "-opponent-preview"
        }
        getByName("release") {
            chanrivaUploadSigningConfig?.let { signingConfig = it }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

tasks.register("verifyPlayReleaseSigning") {
    group = "publishing"
    description = "Build and verify the signed AAB intended for Google Play upload."
    dependsOn("bundleRelease")

    doLast {
        if (!chanrivaSigningConfigured) {
            throw GradleException(
                "Play release verification requires all four CHANRIVA_UPLOAD_* environment variables. " +
                    "Missing environment variables: " + chanrivaMissingSigningEnvironmentNames.joinToString(", ") + ".",
            )
        }

        val bundle = layout.buildDirectory.file("outputs/bundle/release/app-release.aab").get().asFile
        if (!bundle.isFile) {
            throw GradleException("Signed Play release artifact was not found: ${bundle.name}")
        }

        val signingCertificateFingerprints = mutableSetOf<String>()
        try {
            JarFile(bundle, true).use { jar ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                jar.entries().asSequence()
                    .filterNot { entry -> entry.isDirectory || entry.name.startsWith("META-INF/", ignoreCase = true) }
                    .forEach { entry ->
                        jar.getInputStream(entry).use { input ->
                            while (input.read(buffer) != -1) {
                                // Reading every signed entry makes JarFile verify the signature and expose its certificate.
                            }
                        }
                        val entryFingerprints = entry.certificates
                            ?.filterIsInstance<X509Certificate>()
                            ?.mapTo(mutableSetOf()) { certificate ->
                                MessageDigest.getInstance("SHA-256")
                                    .digest(certificate.encoded)
                                    .joinToString(":") { byte -> "%02X".format(byte.toInt() and 0xFF) }
                            }
                            .orEmpty()
                        if (chanrivaExpectedUploadCertificateSha256 !in entryFingerprints) {
                            throw GradleException(
                                "The Play release artifact contains an entry that is not signed with the " +
                                    "expected upload certificate: ${entry.name}",
                            )
                        }
                        signingCertificateFingerprints += entryFingerprints
                    }
            }
        } catch (failure: SecurityException) {
            throw GradleException("The Play release artifact signature is invalid: ${bundle.name}", failure)
        }

        if (signingCertificateFingerprints.isEmpty()) {
            throw GradleException("The Play release artifact is not signed: ${bundle.name}")
        }
        if (chanrivaExpectedUploadCertificateSha256 !in signingCertificateFingerprints) {
            throw GradleException(
                "The Play release artifact is signed with an unexpected certificate. " +
                    "Expected SHA-256: $chanrivaExpectedUploadCertificateSha256; " +
                    "actual SHA-256: ${signingCertificateFingerprints.sorted().joinToString()}",
            )
        }

        logger.lifecycle(
            "Verified signed Play release artifact: ${bundle.name}; " +
                "upload certificate SHA-256: $chanrivaExpectedUploadCertificateSha256",
        )
    }
}

dependencies {
    implementation(project(":core:game"))
    implementation(project(":core:auth"))
    implementation(project(":core:network"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:match"))
    implementation(project(":feature:matchmaking"))
    implementation(project(":feature:records"))
    implementation(project(":feature:review"))
    implementation(project(":feature:theory"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:research"))
    implementation(project(":analysis:api"))
    implementation(project(":analysis:edax"))
    implementation(project(":data:supabase"))
    implementation(project(":transport:webrtc"))
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.compose.material:material-icons-extended:1.6.8")
    implementation("androidx.compose.material3:material3:1.2.1")
    implementation("androidx.compose.ui:ui:1.6.8")
    implementation("androidx.compose.foundation:foundation:1.6.8")
    implementation("androidx.compose.ui:ui-tooling-preview:1.6.8")
    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    implementation("io.coil-kt.coil3:coil-gif:3.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    debugImplementation("androidx.compose.ui:ui-tooling:1.6.8")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.6.8")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.6.8")
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(validatePeoplePlayApiUrl)
}
