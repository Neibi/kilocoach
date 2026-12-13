# 08 – App-Shell: AppContainer, Navigation, core-ui-Theme und Bausteine, Startscreen-Logik

## Ziel
`:app` verdrahtet Datenebene und Features (manuelle DI, D-5), stellt typsichere flache Navigation bereit und entscheidet beim Start zwischen Onboarding und Dashboard. `core-ui` liefert Theme und die ersten gemeinsamen Bausteine. Die Features sind zunächst Platzhalter-Screens.

## Umfang
### Enthalten
- `KilocoachApp : Application` mit `AppContainer` (lazy Singletons: `KilocoachDatabase`, alle Repositories, `SettingsRepository`, `SecretStore`, `BackupService` nach Verfügbarkeit, `SystemClock`, `SystemZoneProvider`, `ObserveDaySummaries`, `ObserveCurrentLogicalDate`).
- `MainActivity` (Single-Activity, edge-to-edge), `KilocoachNavHost`, Routen als `@Serializable`-Objekte/-Klassen je Feature (Datumsargumente als ISO-String, nicht `LogicalDate`, weil `core-domain` kein Serialization-Plugin hat).
- Je Feature ein leerer Graph `fun NavGraphBuilder.xxxGraph(...)` mit Platzhalter-Screen und leerem `XxxDependencies`-Interface (`profile`, `intake`, `activity`, `dashboard`, `weight`), von `AppContainer` implementiert.
- **Flache Navigation:** Bottom-Bar mit vier Zielen **Heute** (Dashboard), **Erfassen** (Mahlzeit; Aktivität erreichbar über Dashboard-Schnellzugriff und „Mehr“), **Gewicht**, **Mehr** (Profil, Zielmarke, Einstellungen, später Auswertung). Begründung: höchstens fünf Ziele nach Material 3, Hauptaktionen mit einem Tipp erreichbar [U1], seltene Dinge gebündelt.
- Startscreen-Logik: `resolveStart(profile: Loadable<Profile?>)` → `Loading` (leerer Screen), `Onboarding` (kein Profil, ohne Bottom-Bar), `Home`.
- `core-ui`: `KilocoachTheme` (Material 3, dynamische Farben ab Android 12, hell/dunkel nach System), `KcalText`, `NumberField` (Dezimalkomma), `HintCard`, Formatierer `formatKcal(value, signed)` und `parseDecimalDe(text)`; Strings in `strings.xml` des Moduls.

### Ausdrücklich nicht enthalten
- Fachliche Screens (09 ff.), Diagramm-Composable (20), Benachrichtigungen, Deep Links.
- Theme-Experimente jenseits Material-3-Standardfarben.

## Betroffene Module und Dateien
- `app/src/main/kotlin/de/apps/kilocoach/KilocoachApp.kt`, `MainActivity.kt`, `AppContainer.kt`, `navigation/KilocoachNavHost.kt`, `Start.kt`, `BottomBar.kt`
- `core-ui/src/main/kotlin/de/apps/kilocoach/ui/theme/Theme.kt`, `…/ui/components/KcalText.kt`, `NumberField.kt`, `HintCard.kt`, `…/ui/format/Formatting.kt`
- `feature-*/src/main/kotlin/de/apps/kilocoach/<feature>/Routes.kt`, `…Graph.kt`, `…Dependencies.kt`
- Tests: `core-ui/src/test/…/FormattingTest.kt`, `app/src/test/…/StartTest.kt`; READMEs von `app`, `core-ui` und allen Features

## Abhängigkeiten
- 05 (Repositories), 06 (Settings, SecretStore). READMEs: `core-data/README.md`, `core-domain/README.md`.

## Akzeptanzkriterien
1. [ ] Kein Feature importiert ein anderes Feature oder `core-data`; Verdrahtung nur in `:app`.
2. [ ] Routen sind typsicher (`@Serializable`), keine String-Routen im Code.
3. [ ] Bottom-Bar zeigt genau Heute, Erfassen, Gewicht, Mehr und ist im Onboarding nicht sichtbar.
4. [ ] `resolveStart` ist reine Funktion mit den Tests unten.
5. [ ] `formatKcal` und `parseDecimalDe` erfüllen die Tabelle.
6. [ ] Alle UI-Texte stehen in `strings.xml`, Deutsch.
7. [ ] Bei Konfigurationswechsel (Drehen) bleibt der Navigationszustand erhalten.
8. [ ] READMEs aller berührten Module aktualisiert, `scripts/check.sh` grün.

## Testfälle
Automatisiert (JVM):
| Eingabe | Erwartung |
|---|---|
| `formatKcal(1530)` / `(0)` / `(−240, signed)` / `(30, signed)` | „1.530 kcal“ / „0 kcal“ / „−240 kcal“ / „+30 kcal“ (Locale de-DE, Minus U+2212) |
| `parseDecimalDe("80,5")` / `("80.5")` / `("80")` | 80,5 / 80,5 / 80,0 |
| `parseDecimalDe("")` / `("8,0,1")` / `("abc")` | `null` |
| `resolveStart(Loading)` | Loading |
| `resolveStart(Loaded(null))` / `Loaded(Profile)` | Onboarding / Home |

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17), Emulator API 31 (hell/dunkel).
1. App frisch installieren und starten → Platzhalter „Onboarding“ ohne Bottom-Bar.
2. (Nach Aufgabe 09) Profil vorhanden → Start zeigt „Heute“ mit Bottom-Bar aus vier Zielen.
3. Jeden Tab antippen → eigener Platzhaltertitel, Zurück-Taste führt zu „Heute“, dort beendet sie die App.
4. Gerät drehen, System auf Dunkel stellen → Zustand bleibt, Farben passen, keine abgeschnittenen Inhalte.
5. Android 12 (API 31): Farben statisch oder dynamisch ohne Absturz.

## Risiken
- Nutzer ohne Profil darf nie in „Heute“ landen (auch nach Prozess-Tod); `Loading` verhindert Aufblitzen des falschen Screens.
- Navigation-Compose-Typsicherheit setzt das Serialization-Plugin in `:app` und den Features voraus (Convention-Plugin aus 00 erweitern, nicht pro Modul).
- Platzhalter-Tab „Gewicht“ bis 19 ist sichtbar und leer; mit einem Satz erklären („kommt in Aufgabe 19“ nur im Code, im UI „Noch nicht verfügbar“).

## Kontextbedarf
Mittel: D-5, ARCHITECTURE „Schichten und Muster“, [U1]–[U3], READMEs aller Module (kurz). Kein Fachcode.

## Agent-Zuschnitt
- **Sonnet:** Container, NavHost, Start-Logik, core-ui-Bausteine, Tests.
- **Haiku:** Feature-Platzhalter (Routes/Graph/Dependencies) nach Muster, strings.xml, READMEs.
- **Opus-Review:** Modulgrenzen (Gradle-Abhängigkeiten prüfen), keine Fachlogik in Composables, Start ohne Flackern, Navigationsbegründung plausibel.
