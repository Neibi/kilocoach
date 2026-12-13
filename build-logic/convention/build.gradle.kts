// Baut die Convention-Plugins. AGP/Kotlin werden nur compileOnly eingebunden; ihre Versionen
// kommen zur Laufzeit vom Root-Build (alias(...) apply false in build.gradle.kts).
plugins {
    `kotlin-dsl`
}

group = "de.apps.kilocoach.buildlogic"

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("jvmLibrary") {
            id = "kilocoach.jvm.library"
            implementationClass = "KilocoachJvmLibraryConventionPlugin"
        }
        register("androidLibrary") {
            id = "kilocoach.android.library"
            implementationClass = "KilocoachAndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "kilocoach.android.compose"
            implementationClass = "KilocoachAndroidComposeConventionPlugin"
        }
        register("androidFeature") {
            id = "kilocoach.android.feature"
            implementationClass = "KilocoachAndroidFeatureConventionPlugin"
        }
        register("androidApplication") {
            id = "kilocoach.android.application"
            implementationClass = "KilocoachAndroidApplicationConventionPlugin"
        }
    }
}
