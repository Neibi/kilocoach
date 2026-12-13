// Gemeinsame Build-Werte und Helfer für alle Convention-Plugins: SDK-Stufen (D-1), Java-Version,
// Lint-Baseline-Pfad und Zugriff auf den Version-Catalog. Die Plugins in dieser Ordnerebene lesen
// sie; Modul-Skripte enthalten diese Werte bewusst nicht (Aufgabe 00, Kriterium 3).
import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

object KilocoachBuild {
    const val MIN_SDK = 31
    const val COMPILE_SDK = 37
    const val TARGET_SDK = 37
    val JAVA_VERSION: JavaVersion = JavaVersion.VERSION_11
    const val LINT_BASELINE = "lint-baseline.xml"
}

val Project.catalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

/** Konfiguration, die für App und Android-Bibliotheken identisch ist. */
fun Project.configureAndroidCommon(android: CommonExtension) {
    android.compileSdk { version = release(KilocoachBuild.COMPILE_SDK) }
    android.defaultConfig.minSdk = KilocoachBuild.MIN_SDK
    android.compileOptions.sourceCompatibility = KilocoachBuild.JAVA_VERSION
    android.compileOptions.targetCompatibility = KilocoachBuild.JAVA_VERSION
    // AGP 9.5.3 legt eine fehlende Baseline beim ersten Lint-Lauf an und bricht den Build ab
    // ("new baseline file was created"). Darum liegt in jedem Android-Modul eine lint-baseline.xml.
    android.lint.baseline = file(KilocoachBuild.LINT_BASELINE)
}

/** Test-Abhängigkeiten nach D-6: JUnit 4 und kotlin-test. */
fun Project.addUnitTestDependencies() {
    dependencies.add("testImplementation", catalog.findLibrary("junit").get())
    dependencies.add("testImplementation", catalog.findLibrary("kotlin-test").get())
}
