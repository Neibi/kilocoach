plugins {
    id("kilocoach.android.application")
}

android {
    namespace = "de.apps.kilocoach"
    defaultConfig {
        applicationId = "de.apps.kilocoach"
        versionCode = 5
        versionName = "1.4"
    }
    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
}

dependencies {
    listOf(
        ":core-domain", ":core-data", ":core-ui", ":feature-profile", ":feature-intake",
        ":feature-activity", ":feature-dashboard", ":feature-weight", ":ai-estimation",
        ":integration-healthconnect", ":integration-openfoodfacts", ":notifications",
    ).forEach { implementation(project(it)) }
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.okhttp)
}
