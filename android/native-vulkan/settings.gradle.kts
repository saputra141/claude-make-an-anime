pluginManagement {
    repositories {
        google()
        // Google-hosted Maven Central mirror reduces transient Maven Central rate-limit failures.
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Prefer the mirror; keep canonical repositories as fallbacks.
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
        mavenCentral()
    }
}

rootProject.name = "FreeMotionVulkan"
include(":app")
