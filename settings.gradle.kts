pluginManagement {
    includeBuild("build-logic")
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
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Kilocoach"
include(
    ":app",
    ":core-domain",
    ":core-data",
    ":core-ui",
    ":feature-profile",
    ":feature-intake",
    ":feature-activity",
    ":feature-dashboard",
    ":feature-weight",
    ":ai-estimation",
    ":integration-healthconnect",
    ":integration-openfoodfacts",
    ":notifications",
)
 