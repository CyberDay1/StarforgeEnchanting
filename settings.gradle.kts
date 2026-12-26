pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.neoforged.net/releases")
        maven("https://maven.kikugie.dev/releases")
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9"
}

stonecutter {
    kotlinController = true

    create(rootProject) {
        version("1.21.1-neoforge", "1.21.1")
        version("26.1.2-neoforge", "26.1.2")
        version("26.2-neoforge", "26.2")
        version("26.3-neoforge", "26.3")
        version("26.4.1-neoforge", "26.4.1")

        mapBuilds { _, _ -> "neoforge.gradle.kts" }

        vcsVersion = "1.21.1-neoforge"
    }
}

rootProject.name = "StarforgeEnchanting"
