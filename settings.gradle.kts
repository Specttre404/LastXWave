pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://storage.googleapis.com/r8-releases/raw") }
        // Kotlin & Compose Compiler Nightlies / EAPs
        maven("https://maven.pkg.jetbrains.space/kotlin/p/kotlin/dev")
        // AndroidX / Jetpack Snapshots
        maven { url = uri("https://androidx.dev/snapshots/latest/artifacts/repository") }
    }
}

plugins {
    id("com.android.settings") version "9.7.0-alpha03"
}

android {
    r8 {
        version = "9.7.0-alpha04"
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
        maven { url = uri("https://androidx.dev/snapshots/latest/artifacts/repository") }
        maven("https://oss.sonatype.org/content/repositories/snapshots/")
        maven("https://maven.pkg.jetbrains.space/kotlin/p/kotlin/dev")
    }
}

rootProject.name = "LastWave"
include(":app")
