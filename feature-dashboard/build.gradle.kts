plugins {
    id("kilocoach.android.feature")
}

android {
    namespace = "de.apps.kilocoach.dashboard"
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(testFixtures(project(":core-domain")))
    testImplementation(libs.kotlinx.coroutines.test)
}
