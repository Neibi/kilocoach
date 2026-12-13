# 10 – Zielmarke und Einstellungen (Defizit-Slider, 6-Monats-Schätzung, Zielgewicht, Basisfaktor)

> **Stand nach Nutzerentscheidung D-73:** Zielgewicht nur mit Untergrenze (BMI 18,5), keine Abweichungsschwelle in den Einstellungen. Die Punkte dazu unten sind überholt.

## Ziel
Der Nutzer stellt Zieldefizit, optionales Zielgewicht und Basisfaktor ein. Änderungen von Faktor und Defizit werden als neue `SettingsPeriod` ab heute gespeichert (D-8); die Vergangenheit bleibt unverändert.

## Umfang
### Enthalten
- Use Case `ObserveDeficitLimits` in `core-domain`: ⌀ TDEE der `CLOSED`-Tage der letzten 14 logischen Tage (inkl. heute) über `ObserveDaySummaries` (D-26) → `DeficitLimits.maxDeficit` [E6].
- Zielmarke-Screen: Slider 100–Maximum in 25er-Schritten (Schritte aus `DeficitLimits.steps`), gespeichert beim Loslassen; Anzeige „Erwarteter Verlust in 6 Monaten“ aus `sixMonthLossKg` [E7] mit Kennzeichnung „Schätzung“; gesperrter Regler plus `HintCard`, wenn das Maximum < 100 ist; Zielgewicht-Feld (optional) mit angezeigter Spanne [E8] (BMI 18,5–24,9, Profilgröße).
- Einstellungsscreen (`feature-profile`): Basisfaktor 1,00–1,60 in 0,05er-Schritten als Stepper mit −/+ und Anzeige „1,20“ (D-55; Werte aus `BaseFactor.values()`; D-8: neue Periode ab heute, Defizit bleibt); Abweichungsschwelle [G6] (Standard 1,0 kg, Bereich 0,5–3,0 in 0,5-Schritten, Vorschlag); Abschnitte „KI“ und „Daten“ als leere Slots (rendern nichts bis 25 bzw. 11).
- Navigation: „Mehr“ → Zielmarke, Einstellungen.

### Ausdrücklich nicht enthalten
- Export/Import (11), API-Key/Modellname (25), Kalibrierungsvorschlag (23), Prognose.

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/energy/ObserveDeficitLimits.kt`, `…/settings/UpdateSettingsPeriod.kt`; Tests in `core-domain/src/test/…`
- `feature-profile/src/main/kotlin/de/apps/kilocoach/profile/target/TargetScreen.kt`, `TargetViewModel.kt`, `…/settings/SettingsScreen.kt`, `SettingsViewModel.kt`, `SettingsSections.kt`, `ProfileGraph.kt`; `res/values/strings.xml`
- `feature-profile/src/test/…/TargetViewModelTest.kt`, `SettingsViewModelTest.kt`; `app/…/AppContainer.kt`; READMEs `feature-profile`, `core-domain`

## Abhängigkeiten
- 09 (Profil, Onboarding, `ProfileGraph`), 02 (`DeficitLimits`, `EnergyCalculator`), 04 (`ObserveDaySummaries`, `SettingsRepository`). READMEs: `core-domain/README.md`, `core-ui/README.md`.

## Akzeptanzkriterien
1. [ ] Slider-Werte nur 100, 125, … bis zum dynamischen Maximum; Speichern erzeugt `SettingsPeriod(validFrom = heute)` mit aktuellem Faktor.
2. [ ] Mehrere Änderungen am selben Tag ergeben eine Periode (ersetzt), keine Dubletten.
3. [ ] Ein Faktorwechsel lässt vergangene `DaySummary` unverändert (Test mit Fakes).
4. [ ] 6-Monats-Schätzung ist als „Schätzung“ beschriftet und nutzt `sixMonthLossKg`.
5. [ ] Zielgewicht außerhalb der Spanne wird abgewiesen, leeres Feld löscht es.
6. [ ] Bei Maximum < 100 ist der Regler gesperrt und ein erklärender Hinweis sichtbar.
7. [ ] Keine zusätzlichen Schalter außer Faktor, Schwelle, Regler, Zielgewicht.
8. [ ] Ist das gespeicherte Defizit größer als das neue Maximum, wird der Wert im Regler begrenzt angezeigt, aber erst bei Nutzeraktion gespeichert.

## Testfälle
Automatisiert:
| Eingabe | Erwartung |
|---|---|
| 3 `CLOSED`-Tage mit TDEE 2076, Mindestzufuhr 1530 | Maximum 500, nicht gesperrt |
| Frau (BMR 1370,25, Faktor 1,2, keine Historie) | TDEE 1644, Mindestzufuhr 1170, Differenz 474 → Maximum 450 |
| Differenz 99 | Maximum 75, gesperrt, Hinweis |
| Regler 300 → 6-Monats-Schätzung | 7,1 kg; 500 → 11,8 kg; 100 → 2,4 kg |
| Zielgewicht „75,0“ bei 180 cm | gültig (Spanne 60,0–80,6); „81“ → Fehler; „59,9“ → Fehler; leer → `null` |
| Faktor 1,2 → 1,3 am 2026-06-10 (Defizit 300) | Perioden: (06-01, 1,2, 300), (06-10, 1,3, 300) |
| Stepper bei 1,00 bzw. 1,60 | „−“ bzw. „+“ deaktiviert; dreimal „−“ ab 1,20 ergibt genau 1,05 (Raster per `BaseFactor.snap`, keine Gleitkomma-Reste) |
| danach Regler 250 am selben Tag | Periode 06-10 → (1,3, 250), weiterhin 2 Perioden |
| `DaySummary` 06-05 vor und nach der Änderung | identisch (TDEE nach 1,2) |
| Schwelle ändern | `AppSettings.divergenceThresholdKg` neu, keine neue Periode |

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17), Emulator API 34.
1. Mehr → Zielmarke → Regler auf 400 ziehen, loslassen → Anzeige „ca. 9,5 kg“ (400·182/7700 = 9,4545) mit der Kennzeichnung „Schätzung“.
2. App schließen und öffnen → 400 bleibt gespeichert.
3. Zielgewicht „40“ eingeben → Fehler mit Spanne; gültigen Wert eingeben → gespeichert.
4. Einstellungen → Basisfaktor 1,3 wählen → Dashboard-TDEE (nach Aufgabe 15) steigt für heute, nicht für gestern.

## Risiken
- Ob das Maximum 14 Tage inkl. heute meint, ist in [E6] offen (Vorschlag oben).
- Schwellen-Bereich 0,5–3,0 ist nicht vorgegeben.
- Kleiner Nebenfehler vermeiden: Regler nicht bei jedem Ziehschritt schreiben.

## Kontextbedarf
Mittel: [E6]–[E8], [G6], D-8, D-16, D-26, `feature-profile/README.md`.

## Agent-Zuschnitt
- **Sonnet:** Use Cases, ViewModels, Screens, Tests.
- **Haiku:** Strings, Slot-Gerüste, README.
- **Opus-Review:** D-8-Verhalten (keine rückwirkende Änderung), Slots wirklich leer, Texte neutral und ohne Druck, Zahlen im Prüfprotokoll nachrechnen.
