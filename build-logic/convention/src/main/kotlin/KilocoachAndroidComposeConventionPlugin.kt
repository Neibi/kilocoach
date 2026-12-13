// Internes Convention-Plugin "kilocoach.android.compose": schaltet Compose ein und bindet BOM,
// Material 3 und UI-Grundlagen ein. Es wird von kilocoach.android.feature, kilocoach.android.application
// und core-ui verwendet, damit die Compose-Konfiguration nur einmal existiert. Voraussetzung ist,
// dass vorher ein Android-Plugin angewendet wurde.
import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

class KilocoachAndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        extensions.getByType<CommonExtension>().buildFeatures.compose = true
        val bom = dependencies.platform(catalog.findLibrary("androidx-compose-bom").get())
        dependencies.add("implementation", bom)
        dependencies.add("implementation", catalog.findLibrary("androidx-compose-material3").get())
        dependencies.add("implementation", catalog.findLibrary("androidx-compose-ui").get())
        dependencies.add("implementation", catalog.findLibrary("androidx-compose-ui-graphics").get())
        dependencies.add("implementation", catalog.findLibrary("androidx-compose-ui-tooling-preview").get())
        dependencies.add("debugImplementation", catalog.findLibrary("androidx-compose-ui-tooling").get())
    }
}
