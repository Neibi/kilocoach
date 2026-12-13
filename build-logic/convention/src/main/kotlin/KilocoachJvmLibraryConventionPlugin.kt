// Convention-Plugin "kilocoach.jvm.library" für reine Kotlin/JVM-Module (core-domain, ohne Android).
// Es setzt Java 11 und die Test-Abhängigkeiten JUnit 4 und kotlin-test. Verwendet wird es von
// core-domain/build.gradle.kts.
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

class KilocoachJvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = KilocoachBuild.JAVA_VERSION
            targetCompatibility = KilocoachBuild.JAVA_VERSION
        }
        extensions.configure<KotlinJvmProjectExtension> {
            compilerOptions.jvmTarget.set(JvmTarget.JVM_11)
        }
        addUnitTestDependencies()
    }
}
