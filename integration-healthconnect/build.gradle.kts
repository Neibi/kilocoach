plugins {
    id("kilocoach.android.library")
}

android {
    namespace = "de.apps.kilocoach.healthconnect"
}

dependencies {
    implementation(project(":core-domain"))
    testImplementation(libs.junit)
    implementation(libs.kotlinx.coroutines.core)
    // api: :app braucht PermissionController und HealthPermission für den Berechtigungsdialog.
    api(libs.androidx.health.connect.client)

}
