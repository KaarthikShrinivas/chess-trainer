import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Bot opponents: turns engine candidate moves into human-like moves per level and style.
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
    api(project(":engine"))

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.test {
    useJUnitPlatform()
    // Settings for the optional calibration run (see CalibrationRun).
    System.getProperties().forEach { key, value ->
        if (key.toString().startsWith("calib.")) systemProperty(key.toString(), value)
    }
}
