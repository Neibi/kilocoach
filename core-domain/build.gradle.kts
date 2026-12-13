plugins {
    id("kilocoach.jvm.library")
    `java-test-fixtures`
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    // Fakes (src/testFixtures) nutzen Flow; andere Module binden sie mit testImplementation(testFixtures(project(":core-domain"))).
    testFixturesImplementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
}
