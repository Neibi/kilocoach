plugins {
    id("kilocoach.android.feature")
}

android {
    namespace = "de.apps.kilocoach.intake"
}

dependencies {
    implementation(project(":ai-estimation"))
    implementation(libs.gms.code.scanner)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(testFixtures(project(":core-domain")))
    testImplementation(libs.kotlinx.coroutines.test)
}
