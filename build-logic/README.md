# build-logic

**Zweck:** Included build mit den Convention-Plugins. Hier (und nur hier) stehen minSdk 31, compileSdk/targetSdk 37, Java 11, der Lint-Baseline-Pfad `lint-baseline.xml` sowie die Test-Abhängigkeiten JUnit 4 und kotlin-test.

**Plugins** (`build-logic/convention/src/main/kotlin`):
- `kilocoach.jvm.library`: Kotlin/JVM-Modul (core-domain).
- `kilocoach.android.library`: Android-Lib (core-data, ai-estimation, integration-*, notifications, core-ui).
- `kilocoach.android.feature`: Android-Lib + Compose + Lifecycle-ViewModel-Compose + Navigation-Compose + Serialization-Plugin (`org.jetbrains.kotlin.plugin.serialization`, für `@Serializable`-Routen) + `:core-domain`/`:core-ui`.
- Intern, über die drei Pflichtplugins hinaus: `kilocoach.android.compose` (Compose-Konfiguration, von feature, application und core-ui genutzt) und `kilocoach.android.application` (für `:app`, damit auch dort SDK-Werte nur in build-logic stehen; wendet ebenfalls das Serialization-Plugin an).

**Abhängigkeiten:** AGP und Kotlin-Gradle-Plugin nur `compileOnly`; Versionen aus `gradle/libs.versions.toml`. Das Serialization-Plugin braucht hier keine eigene `compileOnly`-Abhängigkeit: es liegt über `alias(...) apply false` im Root-Build schon im Classpath und wird nur per ID angewendet. Die Laufzeitbibliothek (serialization-core) kommt für Features und `:app` transitiv über Navigation-Compose.

**API:** Plugin-IDs siehe oben. **Tests:** keine; geprüft durch den Build aller Module (`scripts/check.sh`).
