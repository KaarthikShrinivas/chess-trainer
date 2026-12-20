import java.net.URI
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.chesstrainer.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.chesstrainer.app"
        // Stockfish's Android build targets API 29.
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.3.0"

        ndk {
            // Phones (arm64) and the x86_64 emulator; see scripts/build-stockfish.sh.
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    packaging {
        jniLibs {
            // Stockfish runs as an executable, so it must be extracted to nativeLibraryDir.
            useLegacyPackaging = true
        }
    }

    buildTypes {
        release {
            // Signed with the debug key so the release APK can be sideloaded and installs over debug builds.
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":chess-core"))
    implementation(project(":ui-board"))
    implementation(project(":engine"))
    implementation(project(":bots"))
    implementation(project(":gamestore"))
    implementation(project(":review"))
    implementation(project(":importer"))
    implementation(project(":playstyle"))
    implementation(project(":lessons"))
    implementation(project(":tutor"))

    // On-device language model runtime for the AI coach (Apache 2.0). The model itself is downloaded in the app.
    implementation(libs.litertlm.android)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.kotlinx.coroutines.test)
}

// ---- Stockfish network -----------------------------------------------------------------------
// The NNUE network (98 MB) is downloaded at build time instead of being committed to the repo.

val stockfishNet = "nn-1a298aa575a0.nnue"
/** The network's size; fixed by the hash in its name. The app checks its installed copy against it. */
val stockfishNetBytes = 98_511_183L

abstract class DownloadStockfishNet : DefaultTask() {
    @get:Input abstract val fileName: Property<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun download() {
        val name = fileName.get()
        val target = outputDir.get().file(name).asFile
        if (target.isFile && sha256Prefix(target) == hashFromName(name)) return
        target.parentFile.mkdirs()
        val temp = File(target.parentFile, "$name.part")
        URI("https://tests.stockfishchess.org/api/nn/$name").toURL().openStream().use { input ->
            temp.outputStream().use { input.copyTo(it) }
        }
        check(sha256Prefix(temp) == hashFromName(name)) { "Downloaded $name failed its checksum" }
        check(temp.renameTo(target)) { "Could not move $temp to $target" }
    }

    private fun hashFromName(name: String) = name.removePrefix("nn-").removeSuffix(".nnue")

    private fun sha256Prefix(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }.take(12)
    }
}

val downloadStockfishNet = tasks.register<DownloadStockfishNet>("downloadStockfishNet") {
    fileName.set(stockfishNet)
    outputDir.set(layout.buildDirectory.dir("generated/stockfish/assets"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(downloadStockfishNet, DownloadStockfishNet::outputDir)
        variant.buildConfigFields?.put(
            "STOCKFISH_NET",
            com.android.build.api.variant.BuildConfigField("String", "\"$stockfishNet\"", "Stockfish network asset"),
        )
        variant.buildConfigFields?.put(
            "STOCKFISH_NET_BYTES",
            com.android.build.api.variant.BuildConfigField("long", "${stockfishNetBytes}L", "Stockfish network size in bytes"),
        )
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
