# 00 – Projekt-Setup: Module, build-logic, Sandbox-Build, `scripts/check.sh`

## Ziel
Das Android-Studio-Template wird in die Modulstruktur aus ARCHITECTURE umgebaut (alle Module als kompilierende, leere Gerüste, Convention-Plugins in `build-logic`). Ein Build in der Sandbox (D-2) läuft über `scripts/check.sh` grün, ohne Android Studio unter Windows zu stören.

## Umfang
### Enthalten
- `build-logic` als included build (`pluginManagement { includeBuild("build-logic") }`) mit Convention-Plugins `kilocoach.jvm.library`, `kilocoach.android.library`, `kilocoach.android.feature` (Android-Lib + Compose + Abhängigkeiten auf `core-domain`/`core-ui`, Lifecycle/Navigation-Compose). Gemeinsame Werte: minSdk 31, compileSdk/targetSdk 37 (D-1), Java 11, JUnit 4/kotlin-test (D-6).
- Alle Module aus ARCHITECTURE als leere Gerüste: `core-domain`, `core-data`, `core-ui`, `feature-profile`, `feature-intake`, `feature-activity`, `feature-dashboard`, `feature-weight`, `ai-estimation`, `integration-healthconnect`, `integration-openfoodfacts`, `notifications`; je `build.gradle.kts` (nur Plugin + Namespace `de.apps.kilocoach.<modul>`), `README.md`-Stub (Zweck, Abhängigkeiten, „API: noch leer“, Tests) und Quellordner `src/main/kotlin`.
- Modulabhängigkeiten laut ARCHITECTURE (Features nie untereinander, nie `core-data`).
- `gradle/libs.versions.toml`: Bibliotheken aus D-3 (Navigation Compose, Lifecycle-ViewModel-Compose, Room + KSP, DataStore Preferences, kotlinx.serialization, kotlinx-coroutines-core/-test, OkHttp, Robolectric, kotlin-test, Health Connect, ML Kit GenAI). Versionen werden beim Umsetzen online ermittelt (Stand der Umsetzung, kein Raten). Nur deklarieren, nicht in Module einbinden, außer was für den Build nötig ist.
- `:app` auf minSdk 31, `android:allowBackup="false"` (D-14), `backup_rules.xml`/`data_extraction_rules.xml` anpassen oder entfernen, Platzhaltertext „Kilocoach“ im bestehenden Compose-Screen.
- `scripts/gradle.sh`: setzt `ANDROID_HOME`/`ANDROID_SDK_ROOT=/opt/android-sdk`, ruft `./gradlew` mit `--project-cache-dir $HOME/kilocoach-build/.project-cache` und Init-Script `scripts/sandbox-init.gradle.kts` auf (setzt `layout.buildDirectory` jedes Projekts nach `$HOME/kilocoach-build/<Projektpfad>`; Namen des included build berücksichtigen, damit Pfade nicht kollidieren).
- `scripts/check.sh`: `assembleDebug testDebugUnitTest :core-domain:test lintDebug` mit `--continue`, Voll-Log nach `$HOME/kilocoach-build/last-check.log`, Ausgabe nur „OK/FEHLER“, Task-Zusammenfassung und Fehlerzeilen (`FAILED`, `e: `, `error:`, Lint-Fehler), Exit-Code des Builds.
- `lint-baseline.xml` (je Modul, in dem Lint Altlasten meldet; Pfad per Convention-Plugin), `.gitignore` ergänzen (`build/`, `.gradle/`, `.kotlin/`, `*.iml`, `.idea/` bis auf Freigaben, `local.properties`).
- Android-SDK in der Sandbox: `sdkmanager "platforms;android-37…" "build-tools;<neueste>"` samt `--licenses` (genauen Paketnamen per `--list` ermitteln).
- sdk.dir-Problem: `local.properties` enthält einen Windows-Pfad und wird nicht geändert. Zuerst prüfen, ob AGP bei ungültigem `sdk.dir` auf `ANDROID_HOME` zurückfällt. Wenn nicht, Alternativen erproben und die gewählte in `scripts/README`-Kommentar (Kopf von `gradle.sh`) begründen: (a) Init-Script/Gradle-Property, (b) „Overlay-Verzeichnis“ unter `$HOME` mit Symlinks auf alle Repo-Einträge außer `local.properties` und eigener `local.properties` (`sdk.dir=/opt/android-sdk`).

### Ausdrücklich nicht enthalten
- Jeglicher Fachcode, Room/DataStore-Konfiguration, Navigation, Theme-Umbau (Aufgabe 08).
- Änderungen an `local.properties`, an PROJECT/ARCHITECTURE/DECISIONS.
- Signing/Release-Konfiguration.

## Betroffene Module und Dateien
- `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `.gitignore`
- `build-logic/settings.gradle.kts`, `build-logic/convention/build.gradle.kts`, `build-logic/convention/src/main/kotlin/KilocoachJvmLibraryConventionPlugin.kt` (analog `…AndroidLibrary…`, `…AndroidFeature…`)
- `<modul>/build.gradle.kts`, `<modul>/README.md` für alle zwölf Module; `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/*`
- `scripts/gradle.sh`, `scripts/check.sh`, `scripts/sandbox-init.gradle.kts`, `**/lint-baseline.xml`

## Abhängigkeiten
Keine (Startaufgabe). Voraussetzung: Internetzugang der Sandbox für Maven und `sdkmanager`.

## Akzeptanzkriterien
1. [ ] `settings.gradle.kts` bindet `:app` und alle zwölf Module aus ARCHITECTURE ein, `build-logic` ist included build.
2. [ ] Die drei Convention-Plugins existieren; jede Modul-`build.gradle.kts` hat höchstens ~15 Zeilen.
3. [ ] `minSdk = 31`, `compileSdk`/`targetSdk = 37` stehen nur an einer Stelle (Convention-Plugins), nicht pro Modul.
4. [ ] `core-domain` hat keine Android-Abhängigkeit (`kilocoach.jvm.library`), Features hängen nicht von `core-data` oder untereinander.
5. [ ] Jedes Modul hat eine `README.md` mit Zweck, Abhängigkeiten, API, Tests.
6. [ ] `AndroidManifest.xml` enthält `android:allowBackup="false"`.
7. [ ] `scripts/check.sh` endet mit Exit 0 in der Sandbox und gibt höchstens ~20 Zeilen aus.
8. [ ] Ein absichtlich eingebauter Compile-Fehler erscheint in der Ausgabe von `check.sh` als Fehlerzeile mit Datei:Zeile, Exit ≠ 0 (danach zurückbauen).
9. [ ] `git status` zeigt nach `check.sh` keine Build-Artefakte im Repo (Build-Verzeichnis und Project-Cache liegen unter `$HOME`).
10. [ ] `local.properties` ist unverändert (Prüfsumme vorher/nachher).
11. [ ] `libs.versions.toml` enthält keine Platzhalterversionen; die Versionsquelle ist im Commit-Body genannt.
12. [ ] Der Weg zum sdk.dir-Problem ist im Kopfkommentar von `gradle.sh` dokumentiert.

## Testfälle
Automatisiert: Das vorhandene `ExampleUnitTest` (`app`) und ein triviales Test je Modul (`core-domain`: `kotlin.test` 1+1) laufen über `check.sh`.

| Eingabe | Erwartung |
|---|---|
| `scripts/check.sh` auf sauberem Stand | „OK“, alle vier Tasks grün |
| zweiter Lauf direkt danach | deutlich schneller (Cache/UP-TO-DATE), weiterhin „OK“ |
| `scripts/gradle.sh :core-domain:test` | grün ohne Android-SDK-Zugriff |

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17) oder Emulator API 31 und 34, Android Studio unter Windows.
1. Projekt in Android Studio öffnen, „Sync“ → ohne Fehler, alle Module sichtbar.
2. App starten → leere App mit Platzhaltertext „Kilocoach“.
3. Auf dem API-31-Emulator installieren → startet (minSdk 31 gilt).
4. `git status` unter Windows → keine neuen, ungewollten Dateien (`local.properties` bleibt unversioniert).

## Risiken
- AGP 9.5.3 mit integriertem Kotlin: KSP- und Compose-Plugin-Kompatibilität (Kotlin 2.2.10 im Template) vor Versionswahl prüfen; das JVM-Modul braucht weiterhin `org.jetbrains.kotlin.jvm`.
- Parallele Nutzung des Ordners unter Windows (Studio) und WSL: `.gradle/`, `.kotlin/` und `build/` dürfen nicht vom Sandbox-Lauf erzeugt werden.
- Zu neue Bibliotheksversionen (Zeitpunkt der Umsetzung) – nur stabile Releases.

## Kontextbedarf
Klein: `CLAUDE.md`, D-1 bis D-6, D-14, Tabelle in ARCHITECTURE, bestehende Gradle-Dateien. Keine Fachdokumente nötig.

## Agent-Zuschnitt
- **Sonnet:** Convention-Plugins, Modulgerüste, Skripte, sdk.dir-Experiment, Baseline.
- **Haiku:** Modul-Boilerplate (build.gradle.kts, README-Stubs) nach Muster; `sdkmanager`-Installation und Log-Zusammenfassung.
- **Opus-Review:** Konventionen genau einmal definiert; keine Windows-Artefakte im Repo; `check.sh` verschluckt keine Fehler (Exit-Code!); Versionsangaben belegt; Gerüste ohne Zusatzbibliotheken.
