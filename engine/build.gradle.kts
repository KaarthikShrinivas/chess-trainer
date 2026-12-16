import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin UCI client: talks to any UCI engine process. No Android dependencies.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    api(project(":chess-core"))
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.test {
    useJUnitPlatform()
    // Optional integration test: point at a desktop Stockfish build and its network file.
    System.getenv("STOCKFISH_PATH")?.let { systemProperty("stockfish.path", it) }
    System.getenv("STOCKFISH_NET")?.let { systemProperty("stockfish.net", it) }
}
