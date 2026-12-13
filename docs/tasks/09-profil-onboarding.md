# 09 – Profil und Onboarding (4 Felder, BMR/BMI-Anzeige, Profil bearbeiten)

## Ziel
Der Nutzer legt beim ersten Start sein Profil mit vier Angaben [P1] an. Daraus entstehen Profil, erste Gewichtsmessung [P2], Starttag (D-25) und die erste Einstellungsperiode. Ein Profilscreen zeigt BMR und BMI und erlaubt Bearbeiten.

## Umfang
### Enthalten
- `core-domain`: `ProfileLimits` (Größe 120–230 cm, Gewicht 30–300 kg, Alter 14–100 Jahre am logischen Tag), `ProfileValidator` (liefert Fehlerschlüssel je Feld), `DEFAULT_TARGET_DEFICIT_KCAL = 300`; Use Case `CompleteOnboarding(input)`.
- `CompleteOnboarding` schreibt in dieser Reihenfolge: erste Gewichtsmessung, `AppSettings.startDate`, erste `SettingsPeriod(validFrom = Starttag, baseFactor = 1,2, targetDeficit = min(300, DeficitLimits-Maximum))`, **zuletzt** das Profil (das Profil ist das Startkriterium, ein Abbruch wiederholt den Vorgang gefahrlos).
- Standarddefizit **300 kcal** (Vorschlag): liegt im Regler-Bereich [E6], entspricht laut [E7] etwa 7,1 kg in 6 Monaten (moderat) und ist mit D-16 immer zulässig; änderbar in Aufgabe 10. Ist der Regler gesperrt (`locked`), wird 0 gespeichert (kein Ziel) und der Hinweis aus [E6] angezeigt.
- `feature-profile`: `OnboardingScreen` (Größe, Geburtsjahr, Geschlecht m/w, Gewicht; Dezimalkomma), `OnboardingViewModel`, `ProfileScreen` (Werte, Alter; **Ist** = letzte Messung in kg mit BMI [E2]; **Trend** = Trendgewicht von heute nur in kg; Grundumsatz [E1] aus dem Trendgewicht, beschriftet als Berechnungsbasis, D-72), Bearbeiten-Dialog (Größe, Geburtsjahr, Geschlecht, Gewicht).
- `ProfileScreen` zeigt zusätzlich **„Startgewicht: X kg (seit Datum)“** = die Messung des Starttags (nur Anzeige, kein eigenes Profilfeld; D-72). Wunsch des Nutzers vom 2026-12-04.
- Gewicht ändern im Profil (D-72): **am Starttag** ersetzt der Wert die Startmessung (gleiche `id`, neuer `kg`/`timestamp`/`updatedAt`), es bleibt bei einer Messung; **ab dem Folgetag** entsteht eine **neue** `WeightMeasurement` (heute), nur wenn der Wert vom letzten Messwert abweicht [P2]. `Profile.createdDate` und `startDate` bleiben unverändert.
- Aufräumen aus 08 (D-71): Debug-Knopf „Testprofil anlegen“ entfernen (`app/src/debug|release/kotlin/.../debug/DebugTestProfileButton.kt`, `app/src/debug/res/values/strings.xml`) samt `overlay`-Slot von `onboardingGraph`.

### Ausdrücklich nicht enthalten
- Basisfaktor-Abfrage (nie im Onboarding, [E3]), Zielgewicht, Regler (10), Gewichtsliste/Diagramm (19, 20).

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/profile/ProfileLimits.kt`, `ProfileValidator.kt`, `CompleteOnboarding.kt`; Tests unter `core-domain/src/test/…/profile/`
- `feature-profile/src/main/kotlin/de/apps/kilocoach/profile/onboarding/OnboardingScreen.kt`, `OnboardingViewModel.kt`, `…/profile/ProfileScreen.kt`, `ProfileViewModel.kt`, `ProfileGraph.kt`, `ProfileDependencies.kt`; `res/values/strings.xml`
- `feature-profile/src/test/…/OnboardingViewModelTest.kt`, `ProfileViewModelTest.kt`
- `app/src/main/kotlin/…/AppContainer.kt` (Dependencies-Wiring), READMEs von `feature-profile`, `core-domain`

## Abhängigkeiten
- 08 (Navigation, `NumberField`, `HintCard`, `resolveStart`), 05/06 (über Dependencies), 02 (`EnergyCalculator`, `DeficitLimits`), 03 (`WeightTrend`). READMEs: `core-domain/README.md`, `core-ui/README.md`.

## Akzeptanzkriterien
1. [ ] Onboarding fragt genau vier Felder ab, kein Basisfaktor.
2. [ ] Ungültige Eingaben blockieren „Weiter“ und zeigen eine Meldung am Feld.
3. [ ] Nach Abschluss existieren Profil, Messung, Starttag und eine Periode (Test mit Fake-Repositories), `createdDate` = logischer Tag (02:30 → Vortag).
4. [ ] Profilscreen zeigt BMR ganzzahlig (aus Trend), Ist-Gewicht mit BMI (eine Nachkommastelle, aus Ist) und Trendgewicht ohne BMI.
5. [ ] Gewicht unverändert bearbeiten erzeugt keine neue Messung; geändertes Gewicht ab dem Folgetag genau eine; am Starttag wird die Startmessung ersetzt (weiter genau eine Messung).
6. [ ] Nach erfolgreichem Onboarding landet der Nutzer ohne Zurück-Möglichkeit im Dashboard.
7. [ ] Validator-Grenzen sind als Konstanten in `ProfileLimits` definiert und getestet.

## Testfälle
Automatisiert:
| Eingabe | Erwartung |
|---|---|
| Größe 119 / 120 / 230 / 231 | Fehler / ok / ok / Fehler |
| Gewicht 29,9 / 30 / 300 / 300,1 | Fehler / ok / ok / Fehler |
| Geburtsjahr bei „heute“ 2026: 2012 / 2013 / 1926 / 1925 | ok (14) / Fehler / ok (100) / Fehler |
| Gewicht „80,5“ | 80,5 kg; „80,5kg“ → Fehler; leer → Pflichtfeld-Fehler |
| Onboarding Mann 180 cm, 80 kg, 1986, Instant 2026-06-02 02:30 Berlin | Starttag 2026-06-01, Periode (06-01, 1,2, 300), Profil `createdDate` 06-01, 1 Messung 80,0 |
| Profilscreen Mann (oben, Alter 40) | BMR 1.730 kcal, BMI 24,7 |
| Profilscreen Frau 165 cm, 65 kg, 1996 (Alter 30) | BMR 1.370 kcal (1370,25), BMI 23,9 |
| `DeficitLimits` gesperrt (Maximum < 100) | gespeichertes Defizit 0 |
| Bearbeiten am Folgetag 80,0 → 80,0 / 79,0 | keine / eine neue Messung |
| Bearbeiten am Starttag 80,0 → 79,0 | weiter 1 Messung, Wert 79,0, gleiche `id`; Startgewicht 79,0 |
| Messung 80,0 am 06-01, 79,0 am 06-03, Profil am 06-03 | Trend 79,81 → BMR = 798,1 + 930 = 1728,1 → angezeigt 1.728; Ist 79,0 kg, BMI 24,4 (24,383); Startgewicht 80,0 (seit 01.06.2026) |

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17), Emulator API 31.
1. Frisch installieren, Onboarding mit 180 cm / 1986 / m / 80,5 ausfüllen → „Weiter“ aktiv, danach Dashboard.
2. Zu hohe Größe (250) eingeben → Fehlermeldung am Feld, Weiter gesperrt.
3. Mehr → Profil → BMR 1.735 (80,5 kg: 805 + 1125 − 200 + 5 = 1735), BMI 24,8 (24,846).
4. App beenden und neu starten → direkt Dashboard (kein Onboarding).
5. Am selben Tag Gewicht auf 79,0 ändern → Startgewicht 79,0, Ist 79,0 kg / BMI 24,4, Trend 79,0 kg, BMR 1.720 (Korrektur der Startmessung, D-72).

## Risiken
- Mehrere Schreibzugriffe über Room und DataStore ohne gemeinsame Transaktion: Reihenfolge (Profil zuletzt) ist Teil der Abnahme.
- BMI-Basis geklärt (D-72): BMI aus dem Ist-Gewicht, Trend nur in kg.
- Konstanten für Grenzen und Standarddefizit sind in PROJECT nicht verlangt, ein kurzer D-n-Eintrag ist nötig.

## Kontextbedarf
Mittel: [P1], [P2], [E1], [E2], [E6], D-25, `feature-profile/README.md`, `core-ui/README.md`.

## Agent-Zuschnitt
- **Sonnet:** Validator, Use Case, ViewModels, Screens, Tests.
- **Haiku:** Strings, README-Updates, Fehlertext-Mapping.
- **Opus-Review:** Keine Formelkopie in der UI (BMR/BMI nur über `EnergyCalculator`); Reihenfolge der Writes; Zahlen im Prüfprotokoll nachrechnen.
