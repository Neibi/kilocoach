# Architektur

## Module und Abhängigkeiten

```
:app ──► alle feature-*, core-data, ai-estimation, integration-healthconnect, integration-openfoodfacts, notifications
feature-* ──► core-domain, core-ui          (nie feature ↔ feature, nie core-data)
feature-intake ──► + ai-estimation (nur Interface CalorieEstimator)
core-data, notifications, integration-healthconnect, integration-openfoodfacts, ai-estimation ──► core-domain
core-ui ──► (Compose, Material 3) – keine Fachlogik
core-domain ──► nur Kotlin-Stdlib + kotlinx-coroutines-core
```

| Modul | Typ | Zweck |
|---|---|---|
| `core-domain` | Kotlin/JVM | Modelle, alle Formeln und Regeln, Repository-Interfaces, Use Cases, `Clock`/`ZoneProvider` |
| `core-data` | Android-Lib | Room, DataStore, Repository-Implementierungen, `SecretStore` (Keystore), JSON/CSV-Export und Import, BLS-Nährwertkatalog (eigene, schreibgeschützte Datenbank, D-59) |
| `core-ui` | Android-Lib | Theme, gemeinsame Composables (Zahlenfeld, kcal-Anzeige, Hinweiskarte, Canvas-Liniendiagramm) |
| `feature-profile` | Android-Lib | Onboarding, Profil, Zielmarke, Einstellungsscreen inkl. Daten- und KI-Abschnitt |
| `feature-intake` | Android-Lib | Erfassung (manuell, Gerichteliste, Foto mit Bestandteilen, Barcode), Gerichte-CRUD, Getränke-Abschnitt und Getränketabelle |
| `feature-activity` | Android-Lib | Aktivitätstypen-CRUD und Aktivitätserfassung |
| `feature-dashboard` | Android-Lib | Dashboard, Tagescheck mit Abschluss, Wochenauswertung, kumulierte Bilanz |
| `feature-weight` | Android-Lib | Gewichtserfassung, Diagramm, Trend und Prognose-Anzeige |
| `ai-estimation` | Android-Lib | `CalorieEstimator`-Interface, Provider OpenRouter und Gemini Nano, Auswahl per Capability |
| `integration-healthconnect` | Android-Lib | Health-Connect-Verfügbarkeit, Berechtigungen, Sync von ExerciseSessions zu `ActivityEntry` |
| `integration-openfoodfacts` | Android-Lib | `ProductLookup` über die Open-Food-Facts-API (nur Barcode-Nummer, D-60) |
| `notifications` | Android-Lib | Kanal, 22-Uhr-Alarm, Boot-/Zeit-Receiver, Aktions-Receiver |
| `build-logic` | included build | Convention-Plugins (`kilocoach.android.library`, `.android.feature`, `.jvm.library`) |

Packages: `de.apps.kilocoach.<x>` mit x = `app`, `domain`, `data`, `ui`, `profile`, `intake`, `activity`, `dashboard`, `weight`, `aiestimation`, `healthconnect`, `openfoodfacts`, `notifications`.

Jedes Modul hat eine `README.md` (max. ~40 Zeilen) mit Zweck, öffentlicher Schnittstelle, Abhängigkeiten und Tests.
**Die README ist der Vertrag.** Wer ein Modul nutzt, liest nur dessen README und nicht den Code.

## Schichten und Muster

- Single-Activity (`:app`), Navigation Compose mit typsicheren Routen. Jedes Feature exportiert `fun NavGraphBuilder.xxxGraph(...)` und seine Routen.
- Bildschirm = `@Composable Screen(state, onEvent)` und `ViewModel`, das `StateFlow<UiState>` liefert. Kein Business-Code in Composables.
- **DI manuell** (D-5): `:app` baut einen `AppContainer`. Jedes Feature definiert ein `XxxDependencies`-Interface mit den benötigten Repositories und Use Cases, `:app` implementiert es.
- Slots statt Feature-Abhängigkeiten: Der Tagescheck (dashboard) bekommt `drinksSection: @Composable (LogicalDate) -> Unit`, das `:app` aus feature-intake einsetzt.
- Zeit wird immer über `Clock` und `ZoneProvider` aus `core-domain` geholt, nie über `LocalDate.now()` direkt. Das hält alles testbar.

## Datenmodell (core-domain, Auszug)

Alle Entitäten haben die ID `id: String` (UUID) und `updatedAt: Instant` (für Merge, D-11). Kalorienwerte sind `Int`-kcal, Gewichte `Double`-kg.

| Modell | Felder (zusätzlich zu id/updatedAt) |
|---|---|
| `Profile` | heightCm, birthYear, sex, createdDate: LogicalDate |
| `WeightMeasurement` | logicalDate, timestamp, kg |
| `IntakeEntry` | logicalDate, timestamp, name, kcal, source (MANUAL/DISH/PHOTO_AI/BARCODE/DRINK), dishId?, drinkTypeId?, liters? |
| `Dish` | name, kcal, lastUsedAt? |
| `ActivityType` | name, kind (MET / CYCLING / KCAL_PER_HOUR), met?, defaultKm?, avgSpeedKmh?, kcalPerHour?, hcExerciseType? |
| `ActivityEntry` | logicalDate, typeId, durationMin: Int, distanceKm?, source (MANUAL/HEALTH_CONNECT), sourceApp? (HC-dataOrigin), externalId?, excluded |
| `DrinkType` | name, kcalPerLiter |
| `DayRecord` | logicalDate, closed: Boolean, closedAt? – **UNGÜLTIG wird abgeleitet**, nicht gespeichert (D-7) |
| `SettingsPeriod` | validFrom: LogicalDate, baseFactor (1,00–1,60, Raster 0,05, D-55), targetDeficitKcal (Historie, D-8; Room-Tabelle, D-43) |
| `AppSettings` | startDate? (null bis Onboarding), targetWeightKg?, divergenceThresholdKg (ungenutzt, D-73), aiModelName, portionFactorSmall (0,75), portionFactorLarge (1,25) (D-57) |
| `FoodItem` | blsCode, name, kcalPer100g – statisch aus dem BLS, ohne id/updatedAt, nicht im Export (D-59) |
| `MealEstimate` | name, components: List<EstimatedComponent(name, grams, kcalPer100g)>, fallbackKcal? – KI-Ergebnis, nicht gespeichert (D-56) |

`LogicalDate` ist eine Value-Class um `LocalDate`. Einträge speichern `logicalDate` explizit. Das gilt als Quelle der Wahrheit, damit ein späterer Zeitzonenwechsel nichts verschiebt.

Aktivitäts-kcal, BMR, TDEE und Status sind **abgeleitet** und werden nie gespeichert. Jede Änderung (neues Gewicht, Nachtrag) rechnet die Bilanz automatisch neu ([T4]).

## Zentrale Schnittstellen

Alle in `core-domain`, außer `CalorieEstimator` (liegt in `ai-estimation`, D-44).

```kotlin
interface ProfileRepository { fun observe(): Flow<Profile?>; suspend fun save(p: Profile) }
interface WeightRepository  { fun observeAll(): Flow<List<WeightMeasurement>>; suspend fun upsert(w); suspend fun delete(id) }
interface IntakeRepository  { fun observeDay(d: LogicalDate): Flow<List<IntakeEntry>>; fun observeRange(from, to); suspend fun upsert(e); suspend fun delete(id) }
interface DishRepository, DrinkTypeRepository, ActivityTypeRepository, ActivityRepository  // analog
interface DayRepository     { fun observeRange(from, to): Flow<List<DayRecord>>; suspend fun setClosed(d, closed) }
interface SettingsRepository{ fun observe(): Flow<AppSettings>; fun observePeriods(): Flow<List<SettingsPeriod>>; suspend fun ... }
interface SecretStore       { suspend fun get(key): String?; suspend fun put(key, value); suspend fun clear(key) }
interface BackupService     { suspend fun exportJson(out: OutputStream); suspend fun preview(input): ImportPreview; suspend fun import(input, mode): ImportResult }  // exportCsv ab Aufgabe 11
interface CalorieEstimator  { suspend fun capability(): EstimatorCapability; suspend fun estimate(image: ByteArray): EstimateResult }
interface FoodCatalog       { suspend fun search(query: String, limit: Int = 20): List<FoodItem>; suspend fun bestMatch(name: String): FoodItem? }
interface ProductLookup     { suspend fun byBarcode(code: String): ProductResult }
```

Rechenkern als reine Funktionen bzw. Objekte: `LogicalDay`, `EnergyCalculator`, `ActivityCalculator`, `DayEvaluator`, `WeekAggregator`, `CumulativeBalance`, `WeightTrend`, `Forecast`, `DeficitLimits`, `BaseFactor`, `MealComposition`, `PortionFactors`, `Nutrition`, `FoodMatchRanker`.
Die zentrale Leseschnittstelle für UIs ist der Use Case `ObserveDaySummaries(from, to): Flow<List<DaySummary>>`. Er kombiniert die Repositories und liefert pro Tag Zufuhr, TDEE, Bilanz und Status.

## Plattform-Matrix (minSdk 31, targetSdk 37)

| Funktion | Android 12 (31/32) | Android 13 (33) | Android 14+ (34+) | Erkennung zur Laufzeit |
|---|---|---|---|---|
| Kern-App, Room, Export | ✔ | ✔ | ✔ | – |
| Benachrichtigung 22 Uhr | ✔ ohne Laufzeit-Berechtigung | ✔ `POST_NOTIFICATIONS` nötig | ✔ wie 13 | `NotificationManagerCompat.areNotificationsEnabled()` |
| Health Connect | nur mit installierter Health-Connect-App | wie 12 | im System enthalten | `HealthConnectClient.getSdkStatus()` |
| Gemini Nano (Bild) | ✘ in der Praxis | geräteabhängig | geräteabhängig (Ziel: Pixel 11 Pro) | ML Kit `checkStatus()` |
| OpenRouter | ✔ (Internet und Key) | ✔ | ✔ | Key vorhanden und Netz |
| Foto aufnehmen | ✔ `TakePicture` (keine Kamera-Berechtigung) | ✔ | ✔ | – |
| Barcode-Scan | ✔ Code-Scanner der Play-Dienste (keine Kamera-Berechtigung) | ✔ | ✔ | Fehler beim Scanner-Start → Hinweis und manuelle Eingabe |
| BLS-Nährwerte | ✔ offline | ✔ | ✔ | – |

Nicht verfügbare Funktionen werden deaktiviert dargestellt und mit einem Satz erklärt (z. B. „Health Connect ist nicht installiert – im Play Store installieren“). Eine Versionsprüfung per `SDK_INT` gibt es nur dort, wo die API es verlangt (Berechtigung ab 33).
