// Settings des included build "build-logic": nutzt denselben Version-Catalog wie das Hauptprojekt,
// damit Plugin-Versionen (AGP, Kotlin) nur in gradle/libs.versions.toml stehen.
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
include(":convention")
