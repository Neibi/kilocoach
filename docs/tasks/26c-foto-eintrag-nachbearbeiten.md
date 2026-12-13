# 26c – Foto-Einträge nachträglich im Detail bearbeiten
## Klärung (2026-12-08, D-90)
- Nutzer: Nur Einträge mit Quelle PHOTO_AI öffnen die große Bearbeitungsmaske. Manuelle Einträge, Gerichte und Getränke behalten den einfachen Dialog.
- Nutzer: Die Bestandteile kommen ins JSON-Backup, CSV bleibt unverändert. Umsetzung sofort als Mini-Block B9b.
- Opus: Foto-Einträge, die vor 26c gespeichert wurden, haben keine Bestandteile. Sie und Fallback-Schätzungen ohne Bestandteile behalten den einfachen Dialog.

## Ziel
Ein Tipp auf einen gespeicherten Foto-Eintrag öffnet den Vorschlag aus 26 (Name, kcal, Regler, Bestandteile, Speichern) mit den gespeicherten Werten; „Bearbeiten“ führt wie gewohnt zur Bearbeiten-Seite aus 26a (D-92). „Speichern“ ändert den vorhandenen Eintrag.

## Umfang
### Enthalten
- core-domain: `IntakeEntry.composition: MealComposition?` (Standard `null`), gesetzt nur bei PHOTO_AI mit `editable`. `AddManualIntake` nimmt optional die Komposition an. Neuer Use Case `UpdatePhotoIntake(entry, name, kcal, composition)` behält `id`, `logicalDate` und `timestamp` und setzt `updatedAt = clock.now()`.
- core-data: Room-Spalte `composition` (TEXT, nullable) in der Zufuhr-Tabelle, Migration v2 → v3 mit Test. Gespeichert wird die vollständige `MealComposition` (inklusive `baseline` für „Zurücksetzen“, `portion`, `portionFactor`) als JSON über einen Codec in core-data (kotlinx-serialization, DTOs, keine Annotationen in core-domain). Unlesbares JSON ergibt `null` und keinen Absturz.
- Backup: optionales Feld `composition` je Zufuhr-Eintrag im gleichen DTO-Format. Die Schema-Version bleibt 1. Alte Dateien ohne das Feld werden weiter importiert. Merge und Replace übernehmen das Feld mit dem Eintrag (`updatedAt` entscheidet wie bisher). CSV bleibt unverändert.
- feature-intake: `PhotoGraphRoute` bekommt `entryId: String? = null`. Mit `entryId` lädt das `PhotoViewModel` den Eintrag: Zustand `Suggestion(composition, name, kcalOverride = entry.kcal, falls ≠ composition.kcal())`. Es gibt weder Kamera noch Auto-Start. Der Graph zeigt den Vorschlag (`PhotoRoute`), die Bearbeiten-Seite öffnet erst „Bearbeiten“ (D-92).
  Der Vorschlag im Bearbeiten-Modus zeigt „Speichern“ (über `UpdatePhotoIntake`, danach zurück zur Tagesliste) und „Löschen“ mit Bestätigungsdialog und ohne Rückgängig, dazu keine Hinweiszeile zur Übertragung.
- `IntakeViewModel.onEntryClick`: PHOTO_AI mit `composition != null` → Navigation in den Foto-Graphen mit `entryId`, sonst der einfache Dialog wie bisher.
- Neue Foto-Einträge speichern ihre Komposition (nur bei `editable`).
### Ausdrücklich nicht enthalten
- Bestandteile für manuelle Einträge oder Gerichte, CSV-Spalten, Speichern des Fotos.

## Akzeptanzkriterien
1. [ ] Ein neuer Foto-Eintrag öffnet beim Antippen die Bearbeiten-Seite mit den gespeicherten Gramm, Sperren und Herkünften.
2. [ ] „Zurücksetzen“ stellt den ursprünglichen KI-Stand wieder her, auch nach einem App-Neustart.
3. [ ] „Speichern“ ändert den Eintrag (gleiche `id`, `logicalDate`, `timestamp`; neue `updatedAt`, Name, kcal, Komposition), es entsteht kein zweiter Eintrag.
4. [ ] Alte Foto-Einträge, Fallback-Einträge und alle anderen Quellen öffnen den einfachen Dialog.
5. [ ] Migration v2 → v3 behält alle Daten (Test). Export → Import (Replace und Merge) behält die Komposition. Alte Backups ohne Feld importieren fehlerfrei.
6. [ ] Ein von Hand überschriebener kcal-Wert bleibt beim Öffnen erhalten.
7. [ ] `scripts/check.sh` grün.

## Testfälle
- Codec: Rundreise einer Komposition (gesperrt, USER/BLS/AI, blsCode, ADJUSTED, baseline); kaputtes JSON → `null`.
- Migration 2 → 3 (Room-MigrationTestHelper bzw. vorhandenes Muster), Eintrag bleibt, `composition = null`.
- Backup: Export mit Komposition → Import REPLACE/MERGE → gleich; Datei ohne Feld → `null`.
- `UpdatePhotoIntake`: Felder wie in AK 3, kcal 0 oder > 5000 abgelehnt.
- ViewModel: Laden mit `entryId` → Suggestion mit Override; Speichern → Update statt Add; Löschen.
- IntakeViewModel: Klick auf PHOTO_AI mit/ohne Komposition.

### Manuelle Prüfung (Pixel 11 Pro)
siehe Blockbericht B9b.
