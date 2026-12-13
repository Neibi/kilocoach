plugins {
    id("kilocoach.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "de.apps.kilocoach.openfoodfacts"
}

dependencies {
    implementation(project(":core-domain"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)

    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
}
