// Convention-Plugin "kilocoach.android.library" für Android-Bibliotheksmodule (core-data, core-ui,
// ai-estimation, ...). Es setzt minSdk 31, compileSdk 37, Java 11, den Lint-Baseline-Pfad und die
// Test-Abhängigkeiten. Die Module geben nur noch ihren Namespace an.
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class KilocoachAndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.android.library")
        extensions.configure<LibraryExtension> { configureAndroidCommon(this) }
        addUnitTestDependencies()
    }
}
