import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.changelog")
    id("org.jetbrains.intellij.platform")
}

kotlin {
    jvmToolchain(21)
}

// Plugin metadata patched into plugin.xml at build time (marketplace publication).
intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            // Compatible with 2026.1 (build 261) and every 2026.x release (build 26x).
            sinceBuild = "261"
            untilBuild = "269.*"
        }
        changeNotes = provider {
            "Initial public release of Conference Buddy. See CHANGELOG.md for details."
        }
    }
}

// Read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
dependencies {
    testImplementation(libs.junit)

    // IntelliJ Platform Gradle Plugin Dependencies Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
    intellijPlatform {
        intellijIdea("2026.1.2")
        testFramework(TestFrameworkType.Platform)

        // Compose for Desktop + Jewel runtime, bundled with the IntelliJ Platform (2025.1+).
        // Versions are aligned by the platform itself, so no explicit Compose version is needed.
        bundledModule("intellij.platform.jewel.foundation")
        bundledModule("intellij.platform.jewel.ui")
        bundledModule("intellij.platform.jewel.ideLafBridge")
        bundledModule("intellij.libraries.compose.runtime.desktop")
        bundledModule("intellij.libraries.compose.foundation.desktop")
        bundledModule("intellij.libraries.skiko")

        // Data layer: kotlinx serialization + coroutines + datetime, also bundled with the platform.
        bundledModule("intellij.libraries.kotlinx.serialization.core")
        bundledModule("intellij.libraries.kotlinx.serialization.json")
        bundledModule("intellij.libraries.kotlinx.coroutines.core")
        bundledModule("intellij.libraries.kotlinx.datetime")

        // HTML scraping of /agenda/{id} & /speaker/{id} (no JSON for materials/speaker details).
        bundledModule("intellij.libraries.jsoup")
    }
}
