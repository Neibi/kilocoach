plugins {
    id("kilocoach.android.library")
}

android {
    namespace = "de.apps.kilocoach.notifications"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(project(":core-domain"))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(testFixtures(project(":core-domain")))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.junit)
}
