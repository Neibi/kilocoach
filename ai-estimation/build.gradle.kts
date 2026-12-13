plugins {
    id("kilocoach.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "de.apps.kilocoach.aiestimation"
}

dependencies {
    implementation(project(":core-domain"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.androidx.exifinterface)
    implementation(libs.mlkit.genai.prompt)

    testImplementation(testFixtures(project(":core-domain")))
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
}
