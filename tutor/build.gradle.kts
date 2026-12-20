import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Post-game tutor: picks key moments, finds the tactical pattern behind them and explains it.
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
    api(project(":review"))

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(project(":lessons"))
}

tasks.test {
    useJUnitPlatform()
}
