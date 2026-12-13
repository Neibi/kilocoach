# feature-activity

**Zweck:** Aktivitätstypen-CRUD und Aktivitätserfassung (Aufgabe 14, D-75).

**Typ:** Android-Lib, Convention-Plugin `kilocoach.android.feature` (Package `de.apps.kilocoach.activity`)

**Abhängigkeiten:** `:core-domain`, `:core-ui` (Compose, Lifecycle-ViewModel-Compose, Navigation-Compose über das Convention-Plugin); nie andere Features, nie `:core-data`. Tests: `testFixtures(:core-domain)`, kotlinx-coroutines-test.

**API:**
- `Routes.kt`: `@Serializable data object ActivityGraphRoute` (Graph), `ActivityRoute(dateIso: String? = null)` (Tagesliste, `null` = heute; `:app` zeigt den Graph als Bottom-Bar-Tab „Aktivitäten“ (vorher unter „Mehr“); Dashboard und Tab erreichen ihn über denselben Tab-Wechsel `navigateToTab(ActivityGraphRoute)`) und `ActivityTypesRoute(editTypeId: String? = null)` (Typenverwaltung, öffnet optional direkt den Editor eines Typs).
- `ActivityGraph.kt`: `fun NavGraphBuilder.activityGraph(deps: ActivityDependencies, onNavigate: (Any) -> Unit, onOpenDayCheck: (LogicalDate) -> Unit)`; Startziel `ActivityRoute()`. `:app` übergibt `navController.navigate`. `ActivityScreen(viewModel, onOpenTypes, onEditType, onOpenDayCheck)` (Aufgabe 42) nutzt `DayNavigator`/`DayPickerDialog` aus core-ui (kein eigenes DateBar mehr) und zeigt darunter den Schaltfläche „Tagescheck“.
- `ActivityDependencies.kt`: `activityRepository`, `activityTypeRepository`, `settingsRepository`, `clock`, `observeCurrentLogicalDate`, `observeDaySummaries`, `addActivityEntry`, `deleteActivityType`; `AppContainer` (:app) implementiert es.
- `ActivityScreen.kt` / `ActivityViewModel.kt`: Tageswechsel wie in 12 (Grenzen startDate..heute), Liste der Einträge (Typ, Minuten, km nur bei alten Radeinträgen, kcal, Quelle „Manuell“ / „Health Connect“), Tagessumme, „Aktivität hinzufügen“ (Typ wählen, dann `ActivityEntryDialog.kt`), „Typen verwalten“. Die kcal je Eintrag kommen aus `ActivityEnergy.netKcal` mit dem BMR aus `ObserveDaySummaries(date, date)` (ändert sich mit dem Trendgewicht), Anzeige gerundet. Eintrag antippen: Minuten ändern oder „Löschen“ (Snackbar „Rückgängig“); der Typ ist nicht änderbar. Schritte-Einträge aus Health Connect (`StepsSyncPlan.isStepsEntry`, D-96) heißen „Gehen (Schritte)“ mit Nebentext „Health Connect“, haben keinen Dialog (also kein Bearbeiten und Löschen) und stattdessen den Schalter „Zählt mit“ (`ActivityViewModel.onCountsChange` setzt `excluded` über `ActivityRepository.upsert`); der Hinweis „möglicherweise doppelt“ ist abgeleitet (`StepsSyncPlan.isPossiblyDouble`, `ActivityRow.possiblyDouble`). Ausgeschlossene Einträge bleiben sichtbar, zeigen keine kcal und zählen nicht in die Summe.
- Erfassen: nur Typ und Minuten (vorbelegt mit der Dauer des letzten Eintrags des Typs, sonst 30), kcal-Vorschau live. Ein Typ ohne MET ist gesperrt, der Dialog zeigt „Bitte zuerst den MET-Wert festlegen“ und einen Knopf zum Typ-Editor. Das Eintragsfeld `distanceKm` wird nicht mehr gefüllt; alte Werte bleiben beim Bearbeiten unverändert (D-113).
- `types/ActivityTypeList.kt`, `ActivityTypeEditor.kt`, `ActivityTypeViewModel.kt`: Liste mit anlegen, bearbeiten, löschen. Alle Typen (auch Start-Typen) sind bearbeitbar und löschbar; Der Editor (neu und bearbeiten) hat Name, MET und einen Erklärtext zum Ermitteln des MET-Werts; die Liste zeigt „MET x“. Löschen ist blockiert, solange Einträge den Typ verwenden („Dieser Typ wird noch von Einträgen verwendet und kann nicht gelöscht werden.“).
- Texte in `res/values/strings.xml` des Moduls (Präfix `activity_`). Keine String-Routen. Keine kcal-Formeln in diesem Modul.

## Start-Aktivitätstypen und MET-Quellen (Prüfdatum 2026-12-06)
Seeds in `core-domain/.../seed/ActivityTypeSeeds.kt`, eingefügt vom `ActivitySeeder` (core-data) nur beim Anlegen der Datenbank. Geprüft gegen das Compendium of Physical Activities (2024), pacompendium.com.

| Seed | Art | Code | MET | Beschreibung im Compendium | Quelle |
|---|---|---|---|---|---|
| Gehen | MET | 17190 | 3.8 | Walking, 2.8 to 3.4 mph, level, moderate pace, firm surface | https://pacompendium.com/walking/ |
| Joggen | MET | 12020 | 7.5 | Jogging, general | https://pacompendium.com/running/ |
| Radfahren 20 km/h | MET | 01030 | 8.0 | Bicycling, 12-13.9 mph, leisure, moderate effort (20 km/h = 12,4 mph); Seed-UUID unverändert, Name seit D-113 „Radfahren 20 km/h“ | https://pacompendium.com/bicycling/ |

**Tests:** `ActivityViewModelTest` (Hinzufügen nur mit Typ und Minuten, Vorbelegung aus dem letzten Eintrag, Sperre bei Typ ohne MET, alter Radeintrag behält km, kcal-Anzeige und Trendgewicht, Bearbeiten, Löschen mit Rückgängig, Typen anlegen/ändern, Löschschutz, Schritte-Einträge mit Schalter und Doppelt-Hinweis); ausgeführt über `scripts/check.sh` (bzw. `scripts/gradle.sh :feature-activity:testDebugUnitTest`).
