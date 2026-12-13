// Internes viertes Convention-Plugin "kilocoach.android.application" für :app. Die Aufgabe nennt nur
// drei Plugins; :app braucht aber dieselben SDK-Werte (minSdk/compileSdk/targetSdk dürfen nicht in
// app/build.gradle.kts stehen) und Compose, daher gibt es dieses Plugin. Es nutzt die Helfer aus
// KilocoachBuild.kt und die Compose-Konvention. Zusätzlich wird das Serialization-Plugin angewendet,
// weil :app die @Serializable-Routen der Features und eigene Routen für die typsichere Navigation nutzt.
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class KilocoachAndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("kilocoach.android.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
        extensions.configure<ApplicationExtension> {
            configureAndroidCommon(this)
            defaultConfig.targetSdk = KilocoachBuild.TARGET_SDK
            defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
        addUnitTestDependencies()
        dependencies.add("androidTestImplementation", dependencies.platform(catalog.findLibrary("androidx-compose-bom").get()))
        dependencies.add("androidTestImplementation", catalog.findLibrary("androidx-compose-ui-test-junit4").get())
        dependencies.add("androidTestImplementation", catalog.findLibrary("androidx-espresso-core").get())
        dependencies.add("androidTestImplementation", catalog.findLibrary("androidx-junit").get())
        dependencies.add("debugImplementation", catalog.findLibrary("androidx-compose-ui-test-manifest").get())
    }
}
