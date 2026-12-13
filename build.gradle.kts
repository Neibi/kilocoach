// Root-Build: deklariert die Plugins nur (apply false), damit AGP, Kotlin und KSP einmal im Classpath
// liegen. Die Convention-Plugins aus build-logic bzw. die Modul-Skripte wenden sie pro Modul an.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
