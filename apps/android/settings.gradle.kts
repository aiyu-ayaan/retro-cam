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
