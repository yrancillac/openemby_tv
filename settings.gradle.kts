pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Plugin portal first: it serves the Kotlin plugin markers and is less rate-limited than Maven Central
        gradlePluginPortal()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://maven.jellyfin.org/releases") }
    }
}

rootProject.name = "openemby_tv"
include(":app")

// include(":decoder_ffmpeg")
// project(":decoder_ffmpeg").projectDir = file("libraries/decoder_ffmpeg")