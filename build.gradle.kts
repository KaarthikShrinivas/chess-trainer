// Plugins are declared once here so every module shares the same versions.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.detekt)
}

// Static analysis for every module: code smells, complexity, naming and style.
// Rules live in config/detekt.yml on top of detekt's defaults; run with ./gradlew detekt.
allprojects {
    apply(plugin = "dev.detekt")
    extensions.configure<dev.detekt.gradle.extensions.DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.file("config/detekt.yml"))
        parallel.set(true)
        autoCorrect.set(providers.gradleProperty("detektFix").isPresent)
    }
    dependencies {
        add("detektPlugins", "dev.detekt:detekt-rules-ktlint-wrapper:2.0.0-alpha.8")
    }
}
