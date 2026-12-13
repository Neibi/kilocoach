# integration-healthconnect

**Zweck:** Schritte aus Health Connect lesen (Aufgabe 29, D-96). Nur `READ_STEPS`; keine Sessions, kein Schreiben, kein Hintergrundlesen.

**Typ:** Android-Lib, Convention-Plugin `kilocoach.android.library` (Package `de.apps.kilocoach.healthconnect`)

**Abhängigkeiten:** `:core-domain`, `androidx.health.connect:connect-client` (als `api`, damit `:app` den Berechtigungsdialog starten kann), kotlinx-coroutines-core.

**API:**
- `HealthConnectStepsSource(context, zoneProvider) : StepsSource`: `availability()` über `HealthConnectClient.getSdkStatus` (`SDK_AVAILABLE` = `AVAILABLE`, `SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED` = `NEEDS_INSTALL`, sonst `UNAVAILABLE`); `hasPermission()` über `getGrantedPermissions`; `dailySteps(dates)` ruft je logischem Tag (03:00 bis 03:00 in der Gerätezone, `LogicalDay.startOf`) `aggregate(StepsRecord.COUNT_TOTAL)` mit `dataOriginFilter` = Google Fit (`STEPS_ORIGIN_PACKAGE`, D-99) auf. Der Client entsteht lazy und nur bei `AVAILABLE`; jeder Fehler (zu alter Zeitraum, Berechtigung entzogen) führt zu `false` bzw. einem fehlenden Tag, nie zu einer Exception.
- `HealthConnectStepsSource.REQUIRED_PERMISSIONS`: nur `READ_STEPS`.
- Manifest-Einträge (Berechtigung, `<queries>`, Rationale-Activity, `VIEW_PERMISSION_USAGE`-Alias) und der Knopf mit dem Berechtigungsdialog liegen in `:app` (`AndroidManifest.xml`, `HealthConnectUi.kt`).

**Tests:** keine Unit-Tests (Health Connect braucht ein Gerät); die Logik steht in `core-domain` (`StepsSyncTest`). Prüfung durch den Nutzer auf dem Gerät.
