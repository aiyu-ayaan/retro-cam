pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "RetroCam"
include(":app")       // screens and navigation
include(":core")      // CameraX, GL film pipeline, film recipes, saving (no UI)
include(":ui-shared") // Material 3 Expressive theme, motion and shared components

// Looks: filters/api holds the contract; every other folder in filters/ with a build file is one look,
// included here and added to the app automatically. Adding a look = adding its folder.
file("filters").listFiles { f -> File(f, "build.gradle.kts").exists() }
    ?.sortedBy { it.name }
    ?.forEach { include(":filters:${it.name}") }
