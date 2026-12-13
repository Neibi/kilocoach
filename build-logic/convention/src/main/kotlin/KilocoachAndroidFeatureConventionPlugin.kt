// Convention-Plugin "kilocoach.android.feature" für die feature-*-Module: Android-Bibliothek plus
// Compose, Lifecycle-ViewModel-Compose und Navigation-Compose, das Serialization-Plugin (für die
// typsicheren @Serializable-Routen) sowie die Abhängigkeiten auf :core-domain und :core-ui
// (ARCHITECTURE: Features nie untereinander, nie core-data).
import org.gradle.api.Plugin
import org.gradle.api.Project

class KilocoachAndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("kilocoach.android.library")
        pluginManager.apply("kilocoach.android.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
        dependencies.add("implementation", dependencies.project(mapOf("path" to ":core-domain")))
        dependencies.add("implementation", dependencies.project(mapOf("path" to ":core-ui")))
        dependencies.add("implementation", catalog.findLibrary("androidx-lifecycle-viewmodel-compose").get())
        dependencies.add("implementation", catalog.findLibrary("androidx-navigation-compose").get())
    }
}
