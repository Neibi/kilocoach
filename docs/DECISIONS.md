# Entscheidungen

Format: **D-n Titel**, Entscheidung, Begründung. Änderungen werden ergänzt und nicht überschrieben (Status „ersetzt durch D-x“).

## Plattform und Build

**D-1 minSdk 31, compileSdk/targetSdk 37.**
Android 17 (API 37) ist seit Juni 2026 stabil und im Template bereits gesetzt. Android 12 kostet wenig Zusatzaufwand:
Health Connect gibt es dort als App (der Client erkennt das über `getSdkStatus`), Gemini Nano fällt ohnehin auf OpenRouter zurück, und für die Benachrichtigungsberechtigung genügt ein einziger `SDK_INT ≥ 33`-Zweig.
Unterhalb von 31 kämen ältere Compose- und Keystore-Sonderfälle hinzu, ohne dass es einen Nutzen gäbe. Getestet wird hauptsächlich auf dem Pixel 11 Pro, Emulator-Images API 31 und 34 laufen beim Nutzer.

**D-2 Build-Umgebung.**
Die Claude-Sandbox (Linux, Docker, WSL2) hat kein KVM und kann deshalb keinen Emulator starten. Dort laufen nur `assembleDebug`, JVM-Unit-Tests (inkl. Robolectric) und Lint.
Die Sandbox nutzt ein eigenes SDK unter `/opt/android-sdk`, ein eigenes Gradle-Build-Verzeichnis und einen eigenen Project-Cache. So kommt sie dem Android Studio unter Windows auf demselben Ordner nicht in die Quere (Umsetzung: Aufgabe 00, `scripts/check.sh`).
`local.properties` gehört Android Studio und wird von Claude nicht verändert.
Gerätetests (Benachrichtigung, Health Connect, Gemini Nano, Kamera, Emulator-Images) macht der Nutzer nach den Prüfschritten in der jeweiligen Aufgabe.

**D-3 Stack.**
Kotlin (in AGP 9 integriert), Jetpack Compose mit Material 3, Navigation Compose (typsichere Routen), Room über KSP, DataStore Preferences, kotlinx.serialization (Export und OpenRouter-JSON), OkHttp (nur ein Endpunkt, schlanker als Ktor), Coroutines/Flow.
Health-Connect-Client, ML Kit GenAI Prompt API (Gemini Nano). Kein WorkManager, siehe D-10.

**D-4 Module.**
Die Module aus der Vorgabe plus `core-ui` (gemeinsames Theme und Bausteine, sonst entstünden Duplikate in jedem Feature) und `build-logic` (Convention-Plugins, damit jede Modul-Builddatei nur wenige Zeilen hat).
Gamification bekommt später voraussichtlich ein eigenes `feature-gamification`, siehe Aufgabe 30 (überholt durch D-100: kein eigenes Modul).

**D-5 Manuelle DI statt Hilt.**
Der Objektgraph ist klein (etwa 10 Repositories). Manuelle DI braucht keine Codegenerierung, baut schneller und ist für Agenten und spätere Änderungen vollständig nachvollziehbar.
Umsetzung: `AppContainer` in `:app` und `XxxDependencies`-Interfaces in den Features.

**D-6 Tests.**
Durchgängig JUnit 4 mit kotlin-test und kotlinx-coroutines-test. Room- und Export-Tests laufen mit Robolectric auf der JVM, also auch in der Sandbox.
Compose-UI-Tests gibt es nur, wo sie mit vertretbarem Aufwand stabil laufen. Der Fokus liegt auf `core-domain` und `core-data`.

## Fachliche Präzisierungen

**D-7 UNGÜLTIG wird abgeleitet.**
Gespeichert wird nur `closed`. Der Status berechnet sich aus `closed && zufuhr < mindestzufuhr`. So bleibt er nach Nachträgen und Gewichtsänderungen immer korrekt ([T4]).

**D-8 Einstellungshistorie für Basisfaktor und Zieldefizit.**
Jede Änderung legt eine neue `SettingsPeriod(validFrom = heute)` an. Vergangene Tage behalten den Faktor und das Zieldefizit, die damals galten.
Ohne Historie würde eine Kalibrierung die Vergangenheit rückwirkend umschreiben und das Soll [T8] springen lassen.

**D-9 „Tag abschließen“ aus der Benachrichtigung.**
Seit Android 12 darf ein BroadcastReceiver keine Activity starten (Trampolin-Verbot). Die Benachrichtigung prüft deshalb schon beim Erzeugen, ob der Tag gültig wäre:
- gültig: Die Aktion geht an einen Receiver, der den Tag abschließt und die Benachrichtigung entfernt.
- ungültig: Die Aktion „Tag abschließen“ öffnet direkt den Tagescheck.

Der Receiver prüft beim Tippen erneut. Ist der Tag inzwischen ungültig, schließt er nicht ab und aktualisiert die Benachrichtigung mit dem Text „Zufuhr unter Mindestzufuhr – bitte ergänzen“ (ein Tippen öffnet den Tagescheck).

**D-10 Abend-Push per AlarmManager.**
`setAndAllowWhileIdle(RTC_WAKEUP, 22:00)` ist inexakt, braucht keine Exact-Alarm-Berechtigung und wird trotz Doze ausgeliefert (typisch wenige Minuten Verzögerung).
Der Alarm wird nach jedem Auslösen neu geplant, außerdem nach `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED` und `MY_PACKAGE_REPLACED` sowie bei jedem App-Start.
WorkManager ist für eine feste Uhrzeit ungenauer (Drift bei periodischen Jobs). Vor der Umsetzung wird die aktuelle Dokumentation geprüft.

**D-11 Import-Konfliktregel „Zusammenführen“.**
Gleiche `id`: Der Datensatz mit dem neueren `updatedAt` gewinnt. Unbekannte `id`s kommen hinzu, lokal vorhandene, im Import fehlende bleiben erhalten.
Gerichte, Aktivitätstypen und Getränke werden zusätzlich über den Namen (ohne Groß-/Kleinschreibung) abgeglichen, damit keine Duplikate entstehen.
Für Profil, AppSettings und den `DayRecord` desselben Datums gilt ebenfalls: neueres `updatedAt` gewinnt. SettingsPeriods werden pro `validFrom` zusammengeführt.
„Ersetzen“ löscht alle Daten und importiert dann. Vor jedem Import wird ein Sicherheits-Backup nach `files/backups/` geschrieben, die letzten 5 bleiben erhalten.

**D-12 Health Connect ohne Doppelzählung.**
Übernommen werden nur `ExerciseSessionRecord` der Typen Walking, Running und Biking (inkl. Varianten). Die kcal berechnet die App per [E4] aus der Dauer, HC-Kalorienwerte werden ignoriert.
Gibt es am selben logischen Tag bereits einen manuellen Eintrag desselben Aktivitätstyps, wird der HC-Eintrag mit `excluded = true` und dem Vermerk „möglicherweise doppelt“ angelegt. Der Nutzer kann ihn umschalten.
Die Deduplizierung über Syncs läuft per `externalId`. Weil der Nutzer nur das Handy nutzt (keine Uhr), ist unklar, ob überhaupt Sessions entstehen. Das klärt der Spike in Aufgabe 28.

**D-13 Diagramme mit eigenem Compose-Canvas** (in `core-ui`) statt Chart-Bibliothek.
Gebraucht werden nur Punkte und 2–3 Linien. Eine Bibliothek brächte häufige API-Brüche und mehr Kontextbedarf.

**D-14 API-Key-Speicherung.**
AES-GCM-Schlüssel im Android Keystore, der Chiffretext liegt in einem eigenen DataStore. `androidx.security:security-crypto` ist abgekündigt und wird deshalb nicht verwendet.
`allowBackup=false`, weil das eigene JSON-Backup diese Aufgabe übernimmt und ein Keystore-Chiffretext auf anderen Geräten ohnehin unbrauchbar wäre.

**D-15 Rundung.**
Gerechnet wird intern in `Double`. Die Tageswerte (Zufuhr, TDEE, Bilanz) werden mit `roundToInt` (half-up für positive Werte, Kotlin-Semantik dokumentiert und getestet) auf ganze kcal gerundet. Erst dann wird summiert und gemittelt.
⌀-Werte werden ganzzahlig angezeigt. Gewichte zeigt die App mit 1 Nachkommastelle, kg/Woche mit 2.

**D-16 Mindestzufuhr = BMR − 200 kcal** (Nutzerentscheidung vom 2026-12-03, fest).
Folge: Das Slider-Maximum [E6] liegt rechnerisch fast immer bei 500 (BMR·0,2 + 200 > 500 schon bei BMR ≥ 1500). Der Hinweis bei < 100 bleibt als Schutz trotzdem eingebaut.

**D-17 Portionsfaktoren** klein 0,75 / mittel 1,0 / groß 1,25 auf den KI-Vorschlag. Danach ist die Zahl frei editierbar. **Status: ersetzt durch D-57.**

**D-18 Getränke-Standardwerte (kcal/l):** Cola 420, Saft 450, Bier 430, Sonstiges 400. Alle Werte sind editierbar.

**D-19 MET-Startliste:** Gehen, Joggen, Radfahren, Hallensport (kcal/h) und einige Alltagsaktivitäten. Werte und Codes aus dem Compendium of Physical Activities 2024 (pacompendium.com).
Sie werden in Aufgabe 14 gegen die Quelle geprüft und dort mit Code-Nummer dokumentiert. Radfahren: 12 km, 18 km/h. **Status: Geschwindigkeit ersetzt durch D-63 (20 km/h).**

**D-20 Hallensport** wird brutto in kcal/h angegeben, netto = brutto − BMR/24 pro Stunde ([A3]). Das entspricht den Angaben von Uhren und Tabellen und bleibt mit [E4] konsistent.

**D-21 Ist-Prognose-Bandbreite.**
Aus den Tagesbilanzen der abgeschlossenen Tage der letzten 28 Tage: ⌀ ± Standardfehler ergibt ein frühes und ein spätes Datum. Mindestens 7 abgeschlossene Tage sind nötig, sonst erscheint „zu wenig Daten“.
Ist der ⌀ ≥ 0, erscheint statt eines Datums „Zielgewicht bei aktuellem Verlauf nicht erreichbar“.

**D-22 „Erwartet laut Bilanz“.**
Start ist der Trendwert am Starttag (bzw. an der ersten Messung). Danach gilt erwartet(t) = Start + Σ Bilanz abgeschlossener Tage bis t / 7700.
Die Abweichung [G6] wird pro Tag mit Trend als |erwartet − Trend| geprüft, die Bedingung muss an 21 aufeinanderfolgenden Kalendertagen erfüllt sein.

**D-23 Kalibrierungsvorschlag.**
Über den Zeitraum gilt: Σ(TDEE_echt − TDEE_angenommen) = (erwartete Änderung − Trendänderung) · 7700 (in kg, negativ = Abnahme).
Daraus folgt: Vorschlag = aktueller Faktor + (erwartete Änderung − Trendänderung) · 7700 / Σ BMR der abgeschlossenen Tage.
Beispiel: Erwartet −1,0 kg, Trend −2,0 kg ergibt einen positiven Zuschlag, der echte Umsatz ist also höher.
Er wird auf die erlaubten Werte 1,2 / 1,3 / 1,4 gerundet und nur angezeigt, wenn er vom aktuellen Wert abweicht und [G7] erfüllt ist. **Status: Rundung und Wertebereich ersetzt durch D-55.**

**D-24 Wochenzähler** „x von n“: n = Anzahl der Tage dieser Woche ab dem Starttag. In der laufenden Woche zählen nur Tage bis heute.

**D-25 Starttag** = logischer Tag der Profilanlage. Davor gibt es keine Tage in Statistik und Navigation, ein Import kann ihn aber vorverlegen.

**D-26 Bilanz für das Slider-Maximum:** ⌀ TDEE der abgeschlossenen (gültigen) Tage der letzten 14 Tage. Gibt es keine, gilt BMR × Basisfaktor.

**D-27 CSV:** eine ZIP-Datei (`tage.csv`, `mahlzeiten.csv`, `gewichte.csv`), UTF-8 mit BOM, Trennzeichen `;`, Dezimalkomma (öffnet direkt im deutschen Excel). Gespeichert wird über das Storage Access Framework (kein Speicher-Recht nötig).

**D-28 Keine Mahlzeitkategorie** (Frühstück/Snack …). Sie wäre eine zusätzliche Eingabe ohne Nutzen für die Bilanz ([U1]).

**D-29 Gewichtserinnerung** nur als Dashboard-Hinweis (Nutzerentscheidung vom 2026-12-03).

## Arbeitsweise

**D-30 Nur lokales Git** (Nutzerentscheidung). Pro Aufgabe gibt es einen Branch `task/NN-name`, Commits auf diesem Branch, und nach der Prüfung durch den Nutzer einen Merge nach `master` (Fast-Forward oder Squash).

**D-31 Modellaufteilung.**
Opus plant, klärt Fragen mit dem Nutzer, schreibt Briefings, prüft Diffs und Akzeptanzkriterien und committet.
Sonnet implementiert Code und Tests. Haiku übernimmt mechanische Arbeit: Gradle-Läufe mit kurzer Fehlerzusammenfassung, Seed-Daten, README-Formatierung.
Ablauf: siehe `CLAUDE.md` (seit D-74 in Blöcken).

**D-32 Reihenfolge angepasst (siehe ROADMAP).**
Domain und Daten sind in kleine Aufgaben geteilt. Die App-Shell kommt vor die Features. Der Abend-Push folgt direkt nach dem MVP, weil er den täglichen Abschluss trägt und ohne ihn die Statistik dünn bleibt.

## Präzisierungen aus der Aufgabenplanung (2026-12-03)

Diese Punkte hat Opus festgelegt, weil die Anforderungen sie offen ließen. Der Nutzer kann jede Präzisierung per Rückmeldung ändern.

**D-33 Packages:** `de.apps.kilocoach.<x>` (Liste in ARCHITECTURE).

**D-34 `AppSettings.startDate` ist nullbar** (null bis zum Onboarding).

**D-35 Rundung im Detail:** Aktivitäts-kcal werden pro Eintrag nicht gerundet, erst der Tages-TDEE (D-15). Die Mindestzufuhr ist ein `Int` per `roundToInt`. Die Zielgewicht-Spanne [E8] wird auf 0,1 kg nach innen gerundet (180 cm ergibt 60,0–80,6 kg).

**D-36 Vorzeichen kumuliert [T8]:** Soll = −Σ Zieldefizit (negativ wie die Bilanz), Differenz = Ist − Soll. Positiv heißt: weniger Defizit als geplant. Die UI erklärt das in Worten („240 kcal weniger Defizit als geplant“).

**D-37 Hallensport:** Netto-kcal werden auf ≥ 0 begrenzt. Der Seed hat `kcalPerHour = null`, die Erfassung ist gesperrt, bis der Nutzer einen Wert einträgt.

**D-38 BMI** [E2] mit dem Trendgewicht.

**D-39 Gesperrter Slider** (Maximum < 100): Das Zieldefizit wird auf 0 gesetzt, der Hinweis erklärt den Grund.

**D-40 Fenster für das Slider-Maximum:** die letzten 14 logischen Tage inklusive heute, nur abgeschlossene, gültige Tage (D-26).

**D-41 Grenzen und Standards:**
- Standard-Zieldefizit 300 kcal.
- Profil: Größe 120–230 cm, Gewicht 30–300 kg, Alter 14–100.
- Abweichungsschwelle 0,5–3,0 kg in 0,5er-Schritten, Einstellung in Aufgabe 10.
- Eintrag: kcal 1–5000, Name höchstens 60 Zeichen.
- Gerichtsnamen sind eindeutig, ohne Groß-/Kleinschreibung.
- Restbudget heute = TDEE − Zieldefizit − Zufuhr.
- Der Hinweis auf offene Vortage betrachtet die letzten 7 Tage [N4].
- Aktivitätstypen mit Einträgen lassen sich nicht löschen, nur umbenennen oder bearbeiten.
- `durationMin` ist ein `Int`, die Radfahrzeit wird gerundet.

**D-42 Merge-Ergänzung zu D-11:** `startDate` = das frühere von lokal und Import. Bei gleichem `updatedAt` gewinnt lokal.

**D-43 SettingsPeriods** liegen in Room (Entity in Aufgabe 05, Repository in 06). Das erleichtert Export und Merge.

**D-44 Interface-Orte:** `BackupService` in `core-domain` (feature-profile nutzt ihn ohne `core-data`). `CalorieEstimator` in `ai-estimation`.

**D-45 `ActivityEntry.sourceApp`** (Health-Connect-dataOrigin) zeigt die Quell-App an [A5]. „Möglicherweise doppelt“ wird aus `excluded` und der Quelle Health Connect abgeleitet.

**D-46 Foto-Hinweis [I5]:** eine dauerhafte Hinweiszeile über dem Senden-Button bei externen Providern. Es gibt keinen Dialog und keinen gespeicherten Merker.

**D-47 Kein „Abschluss aufheben“.** [T4] fordert nur Ergänzen und Abschließen.

**D-48 Getränke:** Schnellwert-Chips addieren zum Feldwert. Die Getränkeliste ist fest (4 Typen), nur kcal/l sind editierbar. Seeds kommen per `seedIfEmpty`.

**D-49 Nachgetragene Einträge** für vergangene Tage bekommen als Zeitstempel 12:00 Ortszeit (informativ, `logicalDate` ist maßgeblich).

**D-50 Ist-Prognose (zu D-21):**
- Standardabweichung mit n−1, Tage werden aufgerundet.
- Ist ⌀ + Standardfehler ≥ 0, entfällt das späte Datum, angezeigt wird nur „frühestens am …“.

**D-51** Der Use Case `ObserveCurrentLogicalDate` (Wechsel um 03:00 ohne App-Neustart) gehört in Aufgabe 01.

## Nachträge (2026-12-03, Nutzerwunsch)

**D-52 Datensparsamkeit** [D5]:
- Erhoben werden nur die Profilangaben [P1] und die Einträge. Kein Name, keine E-Mail, kein Standort, keine Kontakte.
- Keine Analyse-, Absturz-, Werbe- oder Tracking-SDKs. Abhängigkeiten werden darauf geprüft (z. B. ML Kit/Play Services nur mit dem nötigen Umfang).
- Einzige Berechtigungen: `INTERNET` (nur OpenRouter und Open Food Facts, D-60), `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` und das Health-Connect-Leserecht für ExerciseSessions. Keine Kamera-Berechtigung (System-Kamera-Intent), kein Speicherrecht (SAF).
- Fotos: vor dem Senden verkleinert und ohne EXIF (kein GPS). Die temporäre Datei wird nach der Schätzung gelöscht. Gemini Nano bevorzugt, weil dabei nichts das Gerät verlässt.
- Logs: In Release-Builds keine Gewichte, kcal oder Namen im Logcat.
- Sicherheits-Backups liegen nur im app-internen Speicher, es bleiben höchstens 5.

**D-53 Kopfkommentar pro Datei:** 2–4 Sätze auf Deutsch zu Zweck, Eingaben und Ausgaben, mit Verweis auf die zusammenhängenden Dateien.
Er ergänzt die Modul-README und hilft bei späteren Änderungen ohne Gesamtüberblick. Er wird bei Änderungen der Datei mitgepflegt.

## Nachträge (2026-12-04, Nutzerentscheidungen zu Energie und Foto)

**D-54 Aktivität netto mit Ruheumsatz statt Körpergewicht („corrected MET“).** Ersetzt die Formel in [E4].
Netto-kcal = (MET − 1) × BMR/24 × Dauer (h), mit dem BMR des Tages ([E1], Trendgewicht).
Die Standardformel setzt 1 MET = 1 kcal pro kg und Stunde an. Das überschätzt bei den meisten Menschen, weil der Ruheumsatz pro kg darunter liegt: bei 80 kg und BMR 1730 sind es 0,90 kcal/kg/h (−10 %), bei 110 kg und BMR 2030 nur 0,77 (−23 %).
Damit rechnet die App genauso wie beim Hallensport ([A3], D-20).

**D-55 Basisfaktor stufenlos 1,00–1,60 in 0,05er-Schritten.** Ersetzt die Werte 1,2 / 1,3 / 1,4 in [E3] und die Rundung in D-23.
Standard bleibt 1,20. In den Einstellungen wählt der Nutzer den Wert in 0,05er-Schritten. Der Kalibrierungsvorschlag wird auf 0,05 gerundet und auf 1,00–1,60 begrenzt.
So kann die Kalibrierung auch unter 1,2 korrigieren, wenn die App mehr Verbrauch annimmt, als der Gewichtstrend zeigt (überschätzte Aktivität, zu niedrig geschätzte Mahlzeiten).
Liegt der rechnerische Vorschlag außerhalb des Bereichs, zeigt die Karte den Grenzwert und einen Satz, dass auch die Einträge geprüft werden sollten.
Der Faktor wird beim Speichern mit `BaseFactor.snap` auf das Raster gebracht, damit Vergleiche wie „≠ aktueller Faktor“ nicht an Gleitkomma-Resten scheitern.

**D-56 Foto-Schätzung in Bestandteilen.**
Die KI liefert statt `{name, kcal}` den Namen der Mahlzeit und ihre Bestandteile mit geschätztem Gewicht und kcal/100 g:
`{"name": "Spaghetti Bolognese", "components": [{"name": "Spaghetti, gekocht", "grams": 250, "kcalPer100g": 150}, …]}`.
Gesamtgewicht G = Σ Gramm, kcal = Σ Gramm × kcal/100 g / 100, gerundet erst am Ende (D-15).
Der Prompt verlangt einfache deutsche Bezeichnungen wie in einer Nährwerttabelle, mit Zubereitungszustand („gekocht“), und nennt versteckte Fette und Soßen (Öl, Butter, Dressing) ausdrücklich.
Fallback: Liefert ein Modell nur `{name, kcal}` (z. B. Nano), skaliert der Regler die kcal wie bisher, und die Bearbeiten-Seite ist mit Erklärung gesperrt.
Die Bestandteile werden nicht gespeichert, der Eintrag bleibt Name plus kcal ([I1]).

**D-57 Portionsregler in Gramm.** Ersetzt D-17.
Klein/mittel/groß skaliert das von der KI geschätzte Gesamtgewicht: G = round(Faktor × G_KI). Die Anzeige nennt Gramm und kcal („klein · ca. 315 g · 495 kcal“).
Mittel = 1,00 ist fest. Klein (Standard 0,75, Bereich 0,50–0,95) und groß (Standard 1,25, Bereich 1,05–2,00) stellt der Nutzer in den Einstellungen ein, in 0,05er-Schritten (`AppSettings.portionFactorSmall`, `portionFactorLarge`).
Feste Grammwerte je Größe wurden verworfen, weil sie nicht für alle Gerichte passen (Nudelteller gegenüber Dessert).
Gesperrte Bestandteile (D-58) skaliert der Regler nicht, er verteilt nur auf die freien. Ändert der Nutzer G auf der Bearbeiten-Seite, steht der Regler auf „angepasst“. Ein neuer Tipp auf den Regler setzt G wieder auf Faktor × G_KI, gesperrte Bestandteile bleiben.

**D-58 Bearbeiten-Seite für Bestandteile (Rechenregeln).** Nutzerentscheidung vom 2026-12-04.
- R1 Bestandteil ändern: Er wird gesperrt (Schloss-Symbol). G bleibt gleich. Die freien Bestandteile teilen sich den Rest G − Σ gesperrt im Verhältnis ihrer aktuellen Gewichte. Haben alle freien zusammen 0 g, wird gleichmäßig verteilt. (ergänzt durch D-102)
- R2 Obergrenze: Gibt es noch einen anderen freien Bestandteil, ist die Eingabe auf G − Σ der anderen gesperrten begrenzt (der Wert wird gekappt, ein Hinweis nennt die Grenze). Für mehr muss der Nutzer zuerst G erhöhen. (ergänzt durch D-102)
- R3 Letzter freier Bestandteil: Sind alle anderen gesperrt, ändert sich G mit (G = Σ aller Bestandteile). (ergänzt durch D-102)
- R4 Gesamtgewicht: Der Nutzer kann G direkt eingeben. Gesperrte bleiben, die freien werden proportional skaliert. Untergrenze ist Σ gesperrt. Sind alle Bestandteile gesperrt, ist G nicht direkt editierbar, ein Hinweis erklärt das Freigeben per Schloss. (ergänzt durch D-102)
- R5 Ein Tipp auf das Schloss hebt die Sperre auf und setzt sie wieder. Der Wert springt dabei nicht, er rechnet erst bei der nächsten Änderung mit.
- R6 Bestandteil hinzufügen (BLS-Suche oder eigener Eintrag, Gramm, kcal/100 g): Er kommt gesperrt dazu, und G wächst um sein Gewicht. Löschen entfernt ihn, und G sinkt entsprechend. Der letzte Bestandteil lässt sich nicht löschen. Begründung: Hinzufügen heißt meist „vergessen“ (etwa das Öl) und soll die anderen nicht verkleinern.
- R7 kcal/100 g eines Bestandteils ist editierbar oder per BLS-Eintrag wählbar. Das ändert nur dessen kcal, keine Gewichte.
- R8 Gramm sind ganze Zahlen ≥ 0. Verteilt wird nach dem Verfahren der größten Reste (bei Gleichstand gewinnt die Listenreihenfolge), damit die Summe genau G ergibt.
- R9 Reset stellt den Stand der KI-Schätzung wieder her: alle Sperren weg, Regler auf mittel, BLS-Zuordnung wie beim ersten Abgleich.
Die Regeln sind reine Funktionen in core-domain (`MealComposition`, Aufgabe 25b).

**D-59 Nährwerte aus dem Bundeslebensmittelschlüssel (BLS 4.0), lokal in der App.** Nutzerentscheidung vom 2026-12-04: schon in der ersten Version der Foto-Erfassung.
- Quelle: Max Rubner-Institut, BLS Version 4.0 (Dezember 2025), 7.140 Lebensmittel inklusive zusammengesetzter Gerichte und Soßen. Open Data unter CC BY 4.0 (blsdb.de, DOI 10.25826/Data20251217-134202-0).
- Übernommen werden nur BLS-Code, Bezeichnung und Energie in kcal/100 g, als eigene, schreibgeschützte Datenbank. Sie gehört nicht in den Export.
- Pflicht nach CC BY: Quellenangabe mit Lizenz und dem Hinweis „nur Energiewerte übernommen“ in den Einstellungen unter „Quellen“ und in der README.
- Abgleich: Für jeden KI-Bestandteil sucht die App den besten BLS-Treffer (alle Wörter müssen passen, bei Gleichstand gewinnt ein zubereiteter Zustand wie „gekocht“ oder „gegart“ und dann die kürzere Bezeichnung). Bei einem Treffer gilt dessen kcal/100 g, sonst der KI-Wert. Jeder Bestandteil zeigt seine Herkunft („BLS“ oder „KI-Schätzung“), ein Tipp öffnet die Suche.
- Keine Websuche durch die KI: Sie ist langsamer, bei OpenRouter meist kostenpflichtig, die Quellen sind unzuverlässig, und mit Nano geht sie nicht.

**D-60 Barcode für verpackte Produkte über Open Food Facts.** Nutzerentscheidung vom 2026-12-04.
Vierter Eingabeweg „Barcode“ ([I2], [I8]). Gescannt wird mit dem Code-Scanner der Play-Dienste, ohne Kamera-Berechtigung in der App (beim Umsetzen prüfen).
Die Produktdaten (Name, kcal/100 g, Portions- und Packungsgröße) kommen von Open Food Facts. Der Nutzer gibt die Grammzahl ein, vorbelegt mit der Portionsgröße, sonst dem Packungsinhalt. Die App rechnet die kcal.
Übertragen wird nur die Barcode-Nummer, und nur beim ausdrücklichen Scannen. Ist das Produkt nicht gefunden oder fehlt die kcal-Angabe, erscheint ein freundlicher Hinweis mit einem Weg zur manuellen Eingabe.
Quellenangabe „Open Food Facts, ODbL“ unter „Quellen“. `IntakeEntry.source = BARCODE`.

**D-61 Erste Teilwoche bleibt eine eigene Woche.** Nutzerentscheidung vom 2026-12-04. Die Woche ab dem Starttag (z. B. Mi–So) wird nicht mit der folgenden vollen Woche zusammengelegt. Sie erscheint in der Wochenauswertung (Aufgabe 21) als eigene Woche mit „x von n“ (D-24), Durchschnitte laufen über ihre n Tage. Jede Woche endet am Sonntag und ist ab Montag 03:00 abgeschlossen ([T6]).

**D-62 Eigene Sportarten als Vorlage, Erfassung in Minuten** (Nutzerentscheidung vom 2026-12-04). Ergänzt [A1].
Der Nutzer legt eine Sportart einmal selbst an (Name und MET-Wert, auswählbar aus der Compendium-Liste) und wählt sie später aus der Liste. Beim Erfassen gibt er nur die Dauer in Minuten ein; die App rechnet die kcal nach [E4]/D-54 mit dem BMR des Tages. Das Minutenfeld ist mit der Dauer des letzten Eintrags dieser Sportart vorbelegt. Es gibt keine Einträge mit festem kcal-Wert.

**D-63 Radfahren: Standard 12 km bei 20 km/h** (Nutzerentscheidung vom 2026-12-04). Ersetzt die 18 km/h aus D-19.
Konstanten `DEFAULT_CYCLING_KM = 12.0` und `DEFAULT_CYCLING_SPEED_KMH = 20.0` in `core-domain`. Die km sind pro Eintrag änderbar (z. B. 3 km im Homeoffice), die Geschwindigkeit in den Einstellungen des Typs. Eine Zeitangabe ist beim Rad nie nötig.

**D-64 Untergrenzen bei Randfällen** (Nutzerentscheidung vom 2026-12-04). Ergänzt D-20 und D-26.
Hallensport mit brutto < BMR/24 ergibt 0 kcal netto statt eines negativen Werts. Das Slider-Maximum [E6] wird nie negativ; unter 100 ist der Regler gesperrt (`locked`) und `steps()` liefert eine leere Liste.

**D-65 Gewichtstrend: Validierung und Randfälle** (Nutzerentscheidung vom 2026-12-04). Ergänzt [G2], [G3], [P2].
`WeightMeasurement` ist ein Datenhalter ohne Prüfung. Die Plausibilität (30–300 kg) prüfen die Eingabe (09, 19) und der Import (07). `WeightTrend` lehnt `kg ≤ 0`, NaN und ∞ per `require` ab, auch bei Messungen nach dem Stichtag. Messungen nach dem Stichtag fließen nicht in den Wert ein. `weeklyChangeKg` ist `null`, solange die erste Messung nach `heute − 14` liegt. `trendAt` rechnet die Reihe bei jedem Aufruf neu; eine Variante auf vorberechneter Reihe kommt in 04a, falls nötig. Das Startgewicht zeigt der Profilscreen als erste Messung an, ohne eigenes Profilfeld (Aufgabe 09).

**D-66 Tagesberechnung: Randfälle und Radfahr-Dauer** (Nutzerentscheidung vom 2026-12-04). Ergänzt D-25, D-54 und [A2].
`ObserveDaySummaries` liefert eine leere Liste, wenn kein Profil, keine `SettingsPeriod`, kein `startDate` oder noch keine Gewichtsmessung existiert. Das Onboarding (09) erfasst das Startgewicht, praktisch tritt der Fall also nicht auf. Tage vor der ersten Messung rechnen mit dem Wert der ersten Messung [P2].
Aktivitäts-kcal rechnen immer mit dem gespeicherten `ActivityEntry.durationMin`. Bei Radfahrten berechnet die Erfassung (14) die Minuten einmal aus km und Geschwindigkeit. Eine spätere Änderung der Geschwindigkeit verändert vergangene Tage nicht (wie D-8).
Fehlt der Aktivitätstyp eines Eintrags oder hat ein KCAL_PER_HOUR-Typ noch keinen `kcalPerHour` (D-37), zählt der Eintrag mit 0 kcal.
Testwerte mit Sport in den Aufgaben 04a, 11, 15 und 29 wurden auf D-54 umgerechnet (06-01: Aktivität 252,29 kcal, TDEE 2328, Bilanz −428).

## Offene Fragen

- **Q-1** Unterstützt Gemini Nano auf dem Pixel 11 Pro Bild-Eingabe über die ML Kit Prompt API, und wie gut schätzt es kcal? Klärt der Spike in Aufgabe 24. **Beantwortet in D-84.**
- **Q-2** Entstehen auf dem Handy ohne Uhr klassifizierte ExerciseSessions in Health Connect, und von welcher App? Klärt der Spike in Aufgabe 28. Fallback: Aufgabe 29 entfällt bzw. wird reduziert. **Beantwortet in D-85.**
- **Q-3** Welches kostenlose OpenRouter-Vision-Modell nehmen wir als Standard? Wird in Aufgabe 25 anhand der aktuellen Modellliste festgelegt. **Beantwortet in D-86.**
- **Q-4** Gamification-Details und Widget bzw. Schnellkachel werden nach dem MVP geplant (Aufgaben 30, 31).
- **Q-5** Legt das Handy ohne Uhr automatisch Walking-Einheiten für Alltagswege an (Bus, Einkauf)? Diese Wege stecken schon im Basisfaktor und würden doppelt zählen. Klärt der Spike in Aufgabe 28. Falls ja, legt Aufgabe 29 eine Mindestdauer oder einen Filter für automatisch erkannte Einheiten fest. **Beantwortet in D-85 (ja).**

**D-67 Woche und kumulierte Bilanz: Parameter und Neuberechnung** (Nutzerentscheidung vom 2026-12-04). Ergänzt [T7], [T8], D-24 und D-36.
`ObserveWeekSummaries(startDate, today)` und `ObserveCumulative(startDate, today)` bekommen Starttag und heute als Parameter, weil sie nur über `ObserveDaySummaries` lesen. Die Wochenliste reicht von der Startwoche bis zur laufenden Woche, die älteste zuerst. Ein heute abgeschlossener Tag zählt mit.
Die kumulierte Bilanz hat kein 3-Tage-Minimum. Ohne abgeschlossene Tage sind Soll, Ist und Differenz 0 und ⌀ ist `null`. ⌀ wird in Woche und kumuliert mit `roundToInt` gerundet (D-15).
Bei jeder Emission werden bewusst alle Tage seit dem Start neu berechnet, ohne Cache und ohne gespeicherte Wochenwerte. Der Aufwand ist gering, und alte Tage können sich durch Nachträge ([T4]), rückwirkende Perioden (D-8), die erste Gewichtsmessung ([P2]) oder einen Import (D-25) noch ändern. Falls es nötig wird, wird das in Aufgabe 31 gemessen.

**D-68 Room-Ebene: Profil, Zeitstempel, Sortierung** (Nutzerentscheidung vom 2026-12-04, Aufgabe 05). Ergänzt D-7, D-11 und D-43.
`ProfileRepository.save` löscht in einer Transaktion das vorhandene Profil und schreibt das neue. Es gibt also höchstens ein Profil, und es trägt die `id` der letzten Speicherung.
`upsert` speichert `updatedAt` so, wie der Aufrufer es übergibt. Nur `DayRepository.setClosed` setzt `updatedAt` und `closedAt` selbst über die `Clock`. Beim Wiederöffnen wird `closedAt` auf `null` gesetzt.
`Instant` wird als Epoch-Millis gespeichert, Zeitstempel mit feinerer Auflösung verlieren also die Stellen unter einer Millisekunde. Vergleiche von `updatedAt` (Merge, D-11) arbeiten deshalb auf Millisekunden.
Aktivitäts-Einträge haben keinen Zeitstempel. Sie werden nach `logicalDate` und dann nach `id` sortiert, das ist stabil, aber nicht chronologisch. Getränke- und Aktivitätstypen werden nach Name sortiert.
Tests mit Robolectric laufen auf SDK 36 (`core-data/src/test/resources/robolectric.properties`).

**D-69 Einstellungen, Perioden und API-Key-Ablage** (Nutzerentscheidung vom 2026-12-04, Aufgabe 06). Ergänzt D-8, D-14 und D-68.
`AppSettings` liegen in einem Preferences-DataStore, `SettingsPeriod` in der Room-Tabelle `settings_period`. Grund: Perioden nutzen dieselben Transaktions- und Exportpfade wie alle übrigen Datensätze, und das Zusammenführen „pro `validFrom`“ (D-11) ist dort einfach. Der DataStore hält nur skalare Werte.
Das Interface bleibt `save(settings)` (ganzes Objekt, `updatedAt` setzt der Aufrufer) und `upsertPeriod(period)`. Gibt es für `validFrom` schon eine Periode, ersetzt die neue sie vollständig, auch ihre `id`. Pro Tag gibt es also höchstens eine Periode. `FakeSettingsRepository` verhält sich genauso.
Im frischen Zustand gilt: `updatedAt = Instant.EPOCH` (beim Import-Merge gewinnt immer die importierte Einstellung), `startDate` und `targetWeightKg` sind `null`, die Schwelle ist 1,0 kg [G6], `aiModelName` leer, die Portionsfaktoren sind 0,75 und 1,25 (D-57).
Der Keystore-Schlüssel (`kilocoach_secret_key`) ist AES-256-GCM, ohne Bindung an die Nutzer-Authentifizierung und ohne StrongBox. Fehlt der Schlüssel, wird er neu erzeugt. Die IV erzeugt der Cipher selbst (12 Byte, dem Chiffretext vorangestellt), das Tag hat 128 Bit. Ein beschädigter oder nicht entschlüsselbarer Wert ergibt bei `get` den Wert `null`, ohne Log. Er bleibt liegen, bis `put` ihn überschreibt.

**D-70 JSON-Backup: Schnittstelle, Namensabgleich, Fehler** (Nutzerentscheidung vom 2026-12-04, Aufgabe 07). Ergänzt D-11, D-42 und D-44.
`BackupService` und seine Typen (`ImportPreview`, `ImportResult`, `BackupDataType`, Fehler- und Warnungscodes, `BackupImportException`) liegen im Package `domain.repository`. `exportCsv` ist bis Aufgabe 11 im Interface auskommentiert.
Fehler und Warnungen sind Codes mit optionalem Detail, die deutschen Texte ordnet die UI zu (Aufgabe 11). `preview` wirft nicht, sondern liefert `errors`. `import` wirft bei ungültiger Datei `BackupImportException`, dann wird nichts geändert und kein Sicherheits-Backup geschrieben. `ImportResult` enthält je Datenart neu/aktualisiert/unverändert, die Warnungen und den Namen des Sicherheits-Backups.
Namensabgleich (trim, ohne Groß-/Kleinschreibung) bei Gerichten, Getränken und Aktivitätstypen: Ein gleicher Name bedeutet dasselbe Objekt, die lokale `id` bleibt, und Verweise aus dem Import werden auf sie umgeschrieben. Den Inhalt liefert das neuere `updatedAt`, bei Gleichstand der lokale Datensatz. Ein `id`-Treffer hat Vorrang. Eindeutige Namen sichert Aufgabe 13.
Profil, DayRecord (pro Datum) und SettingsPeriod (pro `validFrom`): Der neuere Datensatz gewinnt komplett, inklusive `id`. Verwaiste `dishId`/`drinkTypeId` werden `null`, eine verwaiste Aktivitäts-`typeId` bleibt stehen (zählt 0 kcal). Beides wird als Warnung gemeldet.
Sicherheits-Backups heißen nach UTC-Zeit (sortieren chronologisch, auch über Zeitumstellungen). Die Datei ist pretty-printed mit Feldern in Deklarationsreihenfolge, beim Lesen werden unbekannte Felder ignoriert.
kotlinx-serialization ist auf 1.9.0 gesetzt, weil 1.13.0 Kotlin 2.4 verlangt und das Projekt Kotlin 2.2.10 nutzt.

**D-71 App-Shell: Navigation, Ladezustand, Debug-Testprofil, Icons, Zahlen-Eingabe** (Nutzerentscheidung vom 2026-12-04, Aufgabe 08). Ergänzt D-5.
Oben steht `when(resolveStart(...))`: Bei `Loading` erscheint eine leere Fläche, bei `Onboarding` ein eigener NavHost ohne Bottom-Bar und bei `Home` ein Scaffold mit Bottom-Bar (Heute, Erfassen, Gewicht, Mehr) und eigenem NavHost. Tab-Wechsel nach dem Material-Muster (`popUpTo(start) { saveState }`, `launchSingleTop`, `restoreState`). Ausnahme „Mehr“: kein `restoreState`, der Tab öffnet immer die Liste und nicht den zuletzt gewählten Unterpunkt (Nutzertest).
Der Screen „Mehr“ liegt in `:app`, weil er auf zwei Features verweist. Er listet Profil, Zielmarke, Einstellungen (feature-profile) und Aktivitäten (feature-activity). „Auswertung“ kommt mit Aufgabe 21 dazu.
`Loadable<T>` (`Loading`/`Loaded`) liegt in `core-ui` (`ui.state`). Den Profilzustand für den Start hält `StartViewModel` in `:app`.
Nur im Debug-Build zeigt der Onboarding-Platzhalter „Testprofil anlegen“ (180 cm, 1990, männlich). Der Knopf steht in den Source-Sets `app/src/debug` und `app/src/release` (dort leer). Aufgabe 09 entfernt ihn samt dem `overlay`-Slot von `onboardingGraph`.
Die Tab-Icons sind Vektor-Drawables nach Material Symbols (`ic_tab_*.xml`), ohne Icon-Bibliothek. Das Waage-Icon ist eine eigene Zeichnung im gleichen Stil.
`parseDecimalDe` akzeptiert Komma oder Punkt (höchstens ein Trennzeichen), ein führendes Minus, „,5“ und „5,“, aber keine Tausenderpunkte. `formatKcal` nutzt fest `Locale.GERMANY`, das Minus U+2212 und ein normales Leerzeichen vor „kcal“.

**D-72 Profil: Startgewicht, Ist und Trend, Standarddefizit** (Nutzerentscheidung vom 2026-12-06, Aufgabe 09). Ergänzt [P2], [E1], [E2] und D-25.
Am Starttag gibt es genau eine Messung, die Startmessung aus dem Onboarding. Wird am Starttag ein anderes Gewicht eingetragen (Profil, später auch die Gewichtserfassung in Aufgabe 19), ersetzt es die Startmessung (gleiche `id`, neuer Wert, `timestamp` und `updatedAt`) und gilt als Korrektur. Ab dem Folgetag erzeugt ein abweichender Wert wie in [P2] eine neue Messung, ein gleicher Wert keine.
Startgewicht = die Messung des Starttags.
Der Profilscreen unterscheidet Ist und Trend: **Ist** = letzte Messung (größter `timestamp`), ungeglättet, mit BMI [E2] aus diesem Wert. **Trend** = Trendgewicht von heute [G2], nur in kg, ohne BMI. Der Grundumsatz bleibt nach [E1] beim Trendgewicht, weil Ziel, Mindestzufuhr und Aktivitäten damit rechnen, und ist im Profil als Berechnungsbasis beschriftet.
Grenzen in `ProfileLimits`: Größe 120–230 cm, Gewicht 30–300 kg, Alter 14–100 Jahre (Jahr des logischen Tages − Geburtsjahr). Standarddefizit `DEFAULT_TARGET_DEFICIT_KCAL = 300`; ist der Regler gesperrt ([E6]), wird 0 gespeichert.

**D-73 Zielmarke vereinfacht, kein Abweichungshinweis** (Nutzerentscheidung vom 2026-12-06, Aufgabe 10). Ändert [E8] und streicht [G6].
Das Zielgewicht hat nur eine Untergrenze (BMI 18,5 bei der aktuellen Profilgröße, `targetWeightRange(h).start`), nach oben ist es frei; leer löscht es. Ändert sich die Größe, wird die Untergrenze einfach neu berechnet, ohne Sonderbehandlung gespeicherter Werte.
Den Abweichungshinweis [G6] und seine Schwellen-Einstellung gibt es nicht: der Nutzer sieht den Trend selbst. `AppSettings.divergenceThresholdKg` bleibt als ungenutztes Feld bestehen (kein Umbau von Speicher und Export). `Divergence` (22) und `DivergenceHint` (23) entfallen.
Kleinere Festlegungen: Das Slider-Maximum nutzt die 14 logischen Tage inklusive heute; Basisfaktor-Stepper und Regler speichern sofort (Regler erst beim Loslassen), unveränderte Werte schreiben nichts; ein Zurückstellen am selben Tag lässt die heutige Periode mit dem alten Wert stehen. Bei gesperrtem Regler wird er ausgeblendet und nur der Hinweis gezeigt.
Arbeitsregel: Entscheidungen ohne spürbare Wirkung für den Nutzer trifft Claude selbst, mit möglichst wenig Code.

**D-74 Arbeitsablauf in Blöcken** (Nutzerentscheidung vom 2026-12-06, nach Aufgabe 10). Ersetzt „eine Aufgabe pro Session“ aus D-31 und `CLAUDE.md`.
Auswertung der Aufgaben 01–10: Sonnet brauchte 1–15 Minuten, die Kontrolle durch Opus 1–2 Minuten. Die meiste Zeit ging in Klärungsrunden (6–33 Minuten, oft zu Randfällen) und in Nutzertests (8–22 Minuten). Die Tests bei reinen Domain-Aufgaben wiederholten nur `check.sh`.
Neu: Ab Aufgabe 11 gelten die Blöcke B1–B11 aus der ROADMAP. Die Klärung läuft gesammelt vorab für 2–3 Blöcke und nur zu Dingen, die der Nutzer in der App merkt. Pro Session wird ein Block erledigt, mit einem frischen Sonnet-Agenten und einem Commit je Aufgabe auf `block/Bn-name`. Am Ende steht eine Prüfliste für den ganzen Block. Reine Domain- und Datenaufgaben bekommen keinen Nutzertest. Der Bericht nennt nur Abweichungen.
Unverändert: Opus prüft jeden Diff gegen die Akzeptanzkriterien, `check.sh` ist Pflicht, und alles Sichtbare testet der Nutzer auf dem Gerät.

**D-75 Klärung für die Blöcke B1–B3** (2026-12-06; Nutzerentscheidungen sind markiert, den Rest hat Opus nach D-74 festgelegt). Die Details stehen im Abschnitt „Klärung“ der Aufgaben 12–17.
Nutzer: Die Aktivitäten-Startliste besteht nur aus Gehen, Joggen, Radfahren und Hallensport. Auch Start-Typen sind bearbeitbar und löschbar (Löschen nur ohne Einträge). Getränke gibt es nur im Tagescheck. Das Dashboard hat keine Zeile zur Mindestzufuhr.
Opus: Löschen geht über den Dialog plus Rückgängig, ohne Wischen. Der Umschalter zeigt nur verfügbare Wege. Die Tagesliste zeigt keine Uhrzeit. Gerichte werden über ein Stift-Symbol bearbeitet. Das Fenster für offene Vortage umfasst 7 Tage. Es gibt kein „Abschluss aufheben“. Der Tagescheck verlinkt zu den Erfassen-Screens des Tages. Getränke-Chips addieren. Grenzen 5000 kcal und 60 Zeichen.
Nachtrag aus Aufgabe 13: Hinzufügen setzt bei einem Gericht `lastUsedAt` und `updatedAt`. Beim Zusammenführen (D-11) gilt die zuletzt genutzte Version daher als die neuere. Das ist gewollt. Rückgängig setzt `lastUsedAt` nicht zurück.

**D-76 Aktivitäten (Aufgabe 14)** (2026-12-06). MET-Werte wurden am 2026-12-06 auf pacompendium.com geprüft: Gehen 3,8 (17190), Joggen 7,5 (12020), Radfahren 8,0 (01030, 12–13,9 mph). Hallensport startet mit `kcalPerHour = null`, bis dahin ist die Erfassung gesperrt. Das schließt den offenen Punkt aus D-19.
Löschschutz über `ActivityRepository.hasEntriesForType`, der Use Case ist `DeleteActivityType`. Die kcal je Eintrag liefert nur `ActivityEnergy.netKcal`, auch für `ObserveDaySummaries`. Die Rad-Dauer wird kaufmännisch auf ganze Minuten gerundet.
Die Vorbelegung der Dauer (D-62) nimmt den Eintrag des Typs mit dem neuesten `updatedAt`. Ohne Eintrag gilt 30 min.
Grenzen: MET 1–23, km 1–300, Tempo 5–60 km/h, kcal/h 1–3000, Dauer 1–600 min, Name bis 60 Zeichen und eindeutig. Eigene Typen sind immer MET-Typen. Beim Löschen eines Typs gibt es keine zusätzliche Rückfrage.

**D-77 Dashboard (Aufgabe 15)** (2026-12-06). Restbudget = TDEE − Zieldefizit − Zufuhr (`DayBudget.remaining`), das ist die Hauptzahl. Bei 0 heißt es „Noch 0 kcal“. Offene Vortage sind die `OPEN`-Tage in [heute − 7, heute − 1] ab dem Starttag (`OpenDaysNotice`). Ein Tipp darauf öffnet bis Aufgabe 16 „Erfassen“ für den ältesten offenen Tag.
„Noch nichts erfasst“ erscheint, wenn heute weder Zufuhr noch Aktivität erfasst ist. Ohne Tageswerte zeigt das Dashboard einen neutralen Text. Den Starttag liest das Dashboard aus der ersten `DaySummary`.
Nachtrag nach dem Nutzertest: Aktivitäten haben einen eigenen Tab. Die Tabs heißen Heute, Mahlzeiten (vorher Erfassen), Aktivitäten, Gewicht und Mehr. Die Schnellzugriffe auf Home wechseln den Tab, statt den Screen über Home zu legen. Beim Laden zeigt Home einen Ladekreis.

**D-78 Nutzertest B3: Navigation und Getränke neu** (Nutzerentscheidung vom 2026-12-06, Aufgaben 16 und 17). Ersetzt die festen vier Typen und Seeds aus D-18, ändert D-75 (Getränke) und ergänzt D-71. Das neue Datenfeld `amountsMl` ist vom Nutzer freigegeben (D-52).
Navigation: Einträge und „ergänzen“ im Tagescheck öffnen `IntakeRoute(datum)`/`ActivityRoute(datum)` im aktuellen Back-Stack, ohne Tab-Wechsel; Zurück führt zum Tagescheck. Ein Tipp auf einen Bottom-Tab zeigt immer dessen Wurzel (kein `saveState`/`restoreState`); „Heute“ räumt alles bis zum Dashboard ab.
Getränke: Typen sind wie Gerichte nutzerverwaltet (Liste, Anlegen, Bearbeiten, Löschen; Name eindeutig, höchstens 60 Zeichen; kcal/l 1..2000). Je Typ werden Mengen-Buttons aus der festen Menge 0,1 / 0,2 / 0,33 / 0,4 / 0,5 / 0,7 / 0,75 / 1 l gewählt (mindestens eine, Konstanten in `DrinkAmounts`). Seeds nur bei leerer Tabelle: Cola 420 (0,33/0,5/1), Saft 450 (0,2/0,33), Bier 430 (0,33/0,5); „Sonstiges“ entfällt, ein vorhandenes bleibt und ist löschbar.
Room 1 → 2 (`MIGRATION_1_2`, Spalte `amountsMl`, Standard 0,2/0,33/0,5 l); Export/Import enthält `amountsMl`, Dateien ohne das Feld nutzen den Standard (Schema-Version der Datei bleibt 1), unzulässige Werte werden bereinigt.
Tagescheck: keine Textfelder und kein „Übernehmen“. Ein Mengen-Button addiert zum Eintrag des Typs und Tages (ein `IntakeEntry` je Typ und Tag, Deckel 10 l, kcal mit dem aktuellen kcal/l, D-15), „Zurücksetzen“ entfernt das Getränk, „Rückgängig“ gibt es je Getränk und nimmt nur dessen letzte Änderung zurück (Antippen oder Zurücksetzen; Verlauf je Typ nur im ViewModel, eine zurückgesetzte Zeile bleibt mit 0 l sichtbar, bis der Screen verlassen wird). Ein Papierkorb-Symbol „Löschen“ je Getränk entfernt den Eintrag des Tages samt Zeile und Verlauf ohne Rückfrage. Löschen eines Typs lässt Einträge unberührt; sie behalten Name und kcal und können nur noch zurückgesetzt werden.

**D-79 Klärung für die Blöcke B4 und B5** (2026-12-06; Nutzerentscheidungen sind markiert, den Rest hat Opus nach D-74 festgelegt). Die Details stehen im Abschnitt „Klärung“ der Aufgaben 11, 18, 19 und 20.
Nutzer: Der CSV-Export bekommt `aktivitaeten.csv`, und `tage.csv` bekommt eine Spalte `Aktivität_kcal`. Die Abend-Push ist abschaltbar und ihre Uhrzeit einstellbar (Standard an, 22:00). Gewicht wird nur im Gewicht-Tab eingetragen, das Profil zeigt Startgewicht, Ist und Trend nur an. Das Diagramm startet mit 1 Woche, Umschalter 1 W / 2 W / 4 W / 3 M / Alles.
Opus: Push-Uhrzeit 12:00–23:59 (bleibt im logischen Tag). Neue Einstellungsfelder gehen in den JSON-Export, mit Standard bei fehlenden Feldern und Schema-Version 1. Die Startmessung lässt sich bearbeiten, aber nicht löschen. Der Diagramm-Zeitraum wird nicht über einen Neustart hinaus gespeichert.

**D-80 Block B4 umgesetzt (Aufgaben 11, 18)** (2026-12-06). CSV: Zeilenende `\r\n`. Ausgeschlossene Aktivitäten fehlen in `aktivitaeten.csv`, unbekannte Typen heißen „Unbekannt“ mit 0 kcal. Die Import-Vorschau steht auf „Zusammenführen“, „Ersetzen“ zeigt die Warnung.
Push: `AppSettings` hat Standardwerte für `eveningReminderEnabled`/`eveningReminderTime`. Neu geplant wird in `:app`, sobald sich die Einstellungen ändern. Das Flag „Berechtigung schon gefragt“ liegt in den lokalen SharedPreferences, nicht im Export. `MainActivity` ist `singleTop` und reicht Deep Links aus `onNewIntent` weiter. Nach `NeedsConfirmation` bietet die Benachrichtigung nur noch „Ergänzen“. `setAndAllowWhileIdle` kann ab Android 12 bis zu 1 h später auslösen (Doku); das wird im Nutzertest beobachtet.

**D-81 Automatischer Tagesabschluss** (Nutzerentscheidung vom 2026-12-07, Test von B4). Ersetzt den manuellen Abschluss aus [T2]/[T4], D-9 und den Aufgaben 16 und 18 und geht älteren Angaben in den Aufgabendateien vor.
Der Status wird nur abgeleitet: Ein vergangener logischer Tag mit mindestens einer Mahlzeit gilt als ABGESCHLOSSEN, mit Zufuhr unter der Mindestzufuhr als UNGÜLTIG. Heute und vergangene Tage ohne Einträge sind OFFEN. `DayRecord.closed` bleibt in Room und Export, wird aber ignoriert. `CloseDay`, `setClosed` und `CloseDayActionReceiver` entfallen.
Die Abend-Push erinnert nur noch („Hast du heute alles eingetragen?“, Aktion „Ergänzen“) und kommt immer, solange der Schalter an ist. Der Tagescheck zeigt eine Statuszeile statt des Knopfs. Nachträge sind an jedem Tag ab dem Starttag möglich.

**D-82 Gewichtserfassung im Detail** (Aufgabe 19, von Opus festgelegt). Ergänzt D-72 und D-79.
Bearbeiten ändert nur das Gewicht, der Tag bleibt (der Dialog zeigt ihn schreibgeschützt). Eine neue Messung am Starttag ersetzt die Startmessung (`SaveWeightMeasurement`), die Startmessung lässt sich nicht löschen (`DeleteWeightMeasurement.canDelete`). Geprüft wird der Bereich 30,0–300,0 nach dem Runden auf 0,1 (29,96 → 30,0 ist gültig). `UpdateProfile` kennt kein Gewicht mehr. Der Dashboard-Hinweis nennt die Tage seit der letzten Wägung (`WeightReminder.dueDays`).

**D-83 Klärung für die Blöcke B6 und B7** (2026-12-07; Nutzerentscheidungen sind markiert, den Rest hat Opus nach D-74 festgelegt). Die Details stehen im Abschnitt „Klärung“ der Aufgaben 21–24 und 28.
Nutzer: Die Wochenauswertung erreicht man über eine Dashboard-Karte „Diese Woche“ (⌀, Summe, x von n). Die Prognose besteht nur aus Plan und Ist mit Band. Die Linie „erwartet laut Bilanz“ (D-22) und der Kalibrierungsvorschlag (D-23, [G7]) entfallen, also auch `ExpectedSeries` und `Calibration`. Der Nano-Spike testet nur Gemini Nano mit 5 Fotos und dem Bestandteil-Prompt (D-56), ohne OpenRouter-Vergleich. Aktivitäten zeichnet der Nutzer nur automatisch mit Google Fit auf dem Handy auf.
Opus: „Differenz zum Plan“ = Ist − Soll mit Klartext-Zusatz. Beide Spikes laufen auf `block/B7-spikes` als Debug-Activities mit eigenem Launcher-Symbol und werden nie gemergt; nach master kommen nur die Ergebnisse.

**D-84 Ergebnis Spike Gemini Nano (Aufgabe 24, Q-1)** (2026-12-07; Messung durch den Nutzer, Bewertung durch Opus).
Stand: `com.google.mlkit:genai-prompt:1.0.0-beta5`, Pixel 11 Pro, Bestandteil-Prompt aus der Klärung von Aufgabe 24, `temperature = 0.2`, Bild auf 1024 px verkleinert. Die Bibliothek ist mit Kotlin 2.4 gebaut. Der Spike kompiliert mit `-Xskip-metadata-version-check`; Aufgabe 27 braucht vorher ein Kotlin-Update auf 2.4 (dabei D-70, kotlinx-serialization 1.9.0, neu prüfen).

| Foto | Nano: Name, Gramm gesamt | Nano kcal | Referenz | Abw. |
|---|---|---|---|---|
| 1 Curry mit Reis | Curry mit Reis, 650 g | 2300 | ca. 620 (500 g, Schätzung größeres Modell) | +271 % |
| 2 Kartoffeln, Quark, Butter | richtig, 515 g | 461 | 470–615 (Schätzung größeres Modell) | ca. −15 % |
| 3 Salamipizza (Packung) | „Pizza mit Würstchen“, 650 g, Bestandteile unplausibel | 1625 | 854 (Packung) | +90 % |
| 4 Kalbsdöner | „Sandwich mit Fleisch“, 400 g | 752 | ca. 900 (großer Döner) | −16 % |
| 5 Spirelli Chili con Carne | „Pasta mit Tomatensoße und Bohnen“, 700 g | 903 | ca. 850 (500 g gewogen) | +6 % |
| 6 Haferbrei, Apfelmark, Obst | „Porridge mit Nussbutter“, 650 g (150 g Mandelmus statt Apfelmark) | 2026 | ca. 500 | +305 % |

Ergebnis: Bild-Eingabe funktioniert. JSON war 6 von 6 Mal parsebar, die Dauer lag bei 2,0–3,5 s. 3 von 6 Fotos liegen innerhalb von ±20 %, die Ausreißer liegen bei +90 % bis +305 %. Die Gramm-Schätzung ist brauchbar (gewogene Fälle +25 bis +30 %, Foto 2 −10 %). Die großen Fehler entstehen durch falsche kcal/100 g (Foto 1 rechnet ca. 350 kcal/100 g für Curry und Reis) und durch falsch erkannte Bestandteile (Foto 6: Mandelmus statt Apfelmark; Foto 3: Wurst und doppelter Käse). Der Status war schon beim Start AVAILABLE, der Download-Knopf endete sofort mit „fertig“ (Modell lag schon vor). Im Flugmodus funktioniert die Schätzung.
Nutzer: Häufig ganz gut, manches muss man hart korrigieren, ohne Bearbeitung kommt man selten aus.
Empfehlung (Opus): Nano bleibt Provider für die Foto-Erfassung mit der Bestandteil-Form (Aufgabe 27 wie geplant, `MealPrompt` = Prompt aus Aufgabe 24). Die KI-Werte für kcal/100 g sind nicht verlässlich. Deshalb bleibt der BLS-Abgleich (D-59) Pflicht, und kcal/100 g der KI gilt nur ohne BLS-Treffer. Die Bearbeiten-Seite (26a, D-58) ist der Normalfall und kein Sonderfall. Der Vergleich mit dem Cloud-Modell folgt in B8/B9 (Nutzer: „neuer Anlauf mit der KI“) und entscheidet, welcher Provider bei vorhandenem Key Vorrang hat (ProviderSelector in Aufgabe 27).

**D-85 Ergebnis Spike Health Connect (Aufgabe 28, Q-2 und Q-5)** (2026-12-07; Messung durch den Nutzer, Bewertung durch Opus).
Stand: `androidx.health.connect:connect-client:1.1.0`, Pixel 11 Pro (Android 16, Health Connect im System), Google Fit mit aktivierter Synchronisierung, keine Uhr. Der Status ist SDK_AVAILABLE, der Berechtigungsdialog für `READ_EXERCISE` funktioniert.
Ergebnis: 37 Sessions vom 17.11. bis 07.12., alle von `com.google.android.apps.fitness` und alle `AUTOMATICALLY_RECORDED`, ohne Titel. Es gibt nur zwei Typen: Walking (79), 25 Sessions, und Biking (8), 12 Sessions. Die Dauer reicht von 14 bis 136 min, meist 17–60 min, an aktiven Tagen 3–7 Sessions. Am 05.12. kommen so 4 h 50 min Gehen zusammen. Google Fit schreibt seine Historie nach dem Einschalten der Synchronisierung sofort nach Health Connect (Sync wenige Minuten vor dem Test aktiviert). Vom 20.11. bis 28.11. gibt es keine Sessions. Einige Sessions liegen zwischen 00:00 und 03:00 und gehören zum Vortag (logischer Tag [Z1]).
Q-2: Sessions kommen zuverlässig, Quelle ist nur Google Fit. Aufgabe 29 hat **Umfang A**, die Typ-Zuordnung braucht praktisch nur WALKING und BIKING.
Q-5: Ja. Alltagswege tauchen automatisch und vollständig als Walking auf, jede Session dauert mindestens 14 min. Ein Filter nach `recordingMethod` trennt nichts, weil alles automatisch erkannt ist. Ein Import aller Walking-Sessions würde den Basisfaktor deutlich doppelt zählen. Wie Walking übernommen wird (z. B. Mindestdauer, nur bestätigen statt automatisch, oder nur Biking automatisch), ist sichtbares Verhalten und wird in der Klärung von B11 mit dem Nutzer entschieden.

**D-86 Klärung B8/B9: Standardmodell, BLS-Download** (Nutzerentscheidung vom 2026-12-07). Schließt Q-3 vorläufig.
Standard für die Foto-Schätzung ist ein kostenloses OpenRouter-Vision-Modell (`:free`), bewusst mit Rate-Limit (ohne Guthaben ca. 50 Anfragen/Tag) und ohne Datenschutz-Filter. Gewählt in Aufgabe 25 (2026-12-07): `google/gemma-4-31b-it:free` (größtes freies Gemma mit Bildeingabe in der OpenRouter-Liste, `DEFAULT_OPENROUTER_MODEL`). Das Modell bleibt in den Einstellungen änderbar, leer = Standard. Der BLS 4.0 lässt sich aus der Sandbox laden (blsdb.de, ZIP), das Rohmaterial kommt nicht ins Repo. Die Rangfolge Nano/OpenRouter wird in der Klärung von B10 entschieden.

**D-87 Zweiter Anbieter Gemini API und Modellliste** (Nutzerentscheidung vom 2026-12-07, Aufgabe 25c). Ergänzt D-56, D-86.
Neben OpenRouter gibt es die Gemini API (Free Tier) mit eigenem Key. Der Nutzer pflegt in Einstellungen → KI eine Liste aus Anbieter + Modell-ID (frei eingetippt, z. B. ein kostenloses Qwen) und wählt ein aktives Modell; vorbelegt mit je einem Free-Modell, OpenRouter aktiv. Gewechselt wird nur in den Einstellungen, kein automatischer Wechsel bei Fehlern und keine aus dem Netz geladene Modellliste (weniger Code). `AppSettings.aiModelName` entfällt; Modellliste und Keys sind nicht im Export, alte Exporte mit dem Feld bleiben importierbar (Schema v1). Beide Free Tiers dürfen Eingaben zur Produktverbesserung nutzen; die Einstellungen weisen darauf hin. Gemini-Standard (Aufgabe 25c, 2026-12-07): `gemini-3.8-flash` (aktuelles Flash-Modell im Free Tier, Bildeingabe; `DEFAULT_GEMINI_MODEL`). Die Listenregeln liegen einmal in `AiModelsState`.

**D-88 BLS-Abgleich: strenge Regeln für `bestMatch`, BLS-Namen im Prompt** (Opus, 2026-12-07, Aufgabe 25a). Ergänzt D-59.
Ein falscher BLS-Treffer ist schlimmer als keiner (dann gilt der KI-Wert). `bestMatch` verwirft deshalb Kandidaten, in denen der gesuchte Name nur als Beilage nach „mit/in/auf/und“ steht, als Wortanfang eines langen Kompositums (≥ 6 Zusatzbuchstaben) oder als Teil eines Bindestrich-Kompositums. Ganze Wörter und Treffer am Namensanfang gehen vor. `search` bleibt tolerant. `MealPrompt` bittet um BLS-nahe Bezeichnungen mit Beispielen („Teigwaren gekocht“, „Speisequark Magerstufe“). Prüfung mit 20 typischen KI-Namen: 14 brauchbar, 4 ohne Treffer, 2 falsch („Haferflocken“, „Quark, mager“); BLS-nahe Varianten treffen richtig. Tabelle in `tools/bls/README.md`, Korrektur durch den Nutzer in 26a.

**D-89 Foto-Fluss: Temp-Datei und Einstieg** (Opus, 2026-12-08, Aufgabe 26). Ergänzt D-56, D-57.
Im Modus „Foto“ ersetzen „Foto aufnehmen“ und „Aus Galerie“ die manuellen Felder. Der Foto-Screen startet Kamera bzw. Auswahl sofort, ein Abbruch ohne Foto führt zurück. Die Kamera-Datei in `cache/capture/` wird nach jedem Schätzversuch gelöscht (Erfolg, Fehler, Abbruch). „Erneut versuchen“ nutzt die verkleinerten Bytes im Speicher, und „Abbrechen“ bei einem Kamera-Foto führt zurück zur Auswahl. Beim App-Start löscht `TempPhotoStore` nur Dateien, die älter als 10 Minuten sind, damit ein Prozessneustart nach der Kamera das neue Foto nicht verliert. Die Portionsfaktoren gelten so, wie sie bei der Schätzung gelesen wurden. „Zu Einstellungen“ öffnet den Einstellungsscreen ohne Sprung zum KI-Abschnitt.

**D-90 Foto-Einträge speichern ihre Bestandteile** (Nutzerentscheidung vom 2026-12-08, Aufgabe 26c). Ändert D-56 (letzter Satz) und [I1] für Foto-Einträge.
Ein Foto-Eintrag speichert zusätzlich seine `MealComposition` (Bestandteile, Sperren, KI-Stand für „Zurücksetzen“). Ein Tipp auf den Eintrag öffnet den Foto-Vorschlag mit den gespeicherten Werten (D-92), von dort „Bearbeiten“ (26a). Andere Quellen sowie alte Foto- und Fallback-Einträge behalten den Dialog mit Name und kcal. Die Bestandteile stehen im JSON-Backup (optionales Feld, Schema v1), nicht in der CSV. Löschen aus dem Vorschlag erfolgt mit Bestätigung und ohne Rückgängig (weniger Code).

**D-91 Foto-Einträge kennzeichnen, Vorschlag als Gericht übernehmen, Tagesliste nur bei „Manuell“** (Nutzerwunsch vom 2026-12-08, Aufgabe 26d).
Foto-Einträge tragen in der Tagesliste ein Kamera-Symbol. Der Foto-Vorschlag hat „Zur Gerichteliste“: Das übernimmt Name und kcal, keine Bestandteile, und meldet eine Dublette, statt zu überschreiben. Im Mahlzeiten-Tab zeigen nur noch der Modus „Manuell“ die Tagesliste und die Summe.

**D-92 Gespeicherter Foto-Eintrag öffnet den Vorschlag** (Nutzerwunsch vom 2026-12-08, nach dem Test von 26d). Ändert D-90.
Ein Tipp auf einen Foto-Eintrag mit Bestandteilen öffnet den Foto-Vorschlag (Name, kcal, Regler, Bestandteile, „Zur Gerichteliste“, Speichern, Löschen) und nicht mehr direkt die Bearbeiten-Seite. Zur Bearbeitung geht es dort wie gewohnt über „Bearbeiten“. So erreicht man „Zur Gerichteliste“ ohne Umweg.

**D-93 „Zur Gerichteliste“ auch im Dialog „Eintrag bearbeiten“** (Nutzerwunsch vom 2026-12-08). Ergänzt D-91.
Der einfache Bearbeiten-Dialog hat ebenfalls „Zur Gerichteliste“, nicht für Einträge aus der Gerichteliste und nicht für Getränke. Übernommen werden Name und kcal der aktuellen Eingabe über `SaveDish`. Das Ergebnis („hinzugefügt“ bzw. „gibt es schon“) steht als Zeile im Dialog, weil eine Snackbar hinter dem Dialog verdeckt wäre. Layout: unten „Abbrechen“ und „Speichern“, darüber eine Zeile mit „Löschen“ links und „Zur Gerichteliste“ rechts.

**D-94 Gemini Nano als wählbares Modell, Barcode mit Gerichteliste** (Nutzerentscheidung vom 2026-12-08, Klärung B10). Entscheidet die offene Rangfolge aus D-84, ergänzt D-87.
Nano bekommt keinen Vorrang und es gibt keine automatische Auswahl. Es ist ein fester, nicht löschbarer Eintrag in der Modellliste der Einstellungen. Auf Geräten ohne Nano ist er ausgegraut. Die Barcode-Produktkarte (26b) hat „Zur Gerichteliste“. Das Kotlin-Upgrade auf 2.4 ist der erste Schritt von B10 und ändert minSdk 31 nicht.

**D-95 Kotlin 2.4** (Opus, B10, 2026-12-08). Ersetzt den Versionsstand aus D-70.
Kotlin 2.4.21 (Compose-Compiler und Serialization-Plugin über dieselbe Version), kotlinx-serialization 1.13.0, KSP 2.3.15 und AGP 9.5.3 bleiben. minSdk bleibt 31. Damit lässt sich `genai-prompt` ohne `-Xskip-metadata-version-check` einbinden.

**D-96 Health Connect: nur Schritte mit Sockel** (Nutzerentscheidung vom 2026-12-09, Klärung B11). Ersetzt den Session-Umfang aus Aufgabe 29 und D-85 (Umfang A), ändert D-12.
Übernommen werden nur Tagesschritte (`READ_STEPS`), keine Sessions. Walking-Sessions würden Alltagswege doppelt zählen, und Rad-Sessions sind ungenau (6 km als 1,2 km, 18 als 27 min). Pro logischem Tag gilt: (Schritte − Sockel) / 100 = Minuten Gehen, als ein HC-Eintrag des Gehen-Typs. Der Sockel ist in den Einstellungen änderbar (Default 3000) und wirkt nicht rückwirkend, weil der Sync nur Einträge von heute und gestern aktualisiert. Übernommen wird rückwirkend ab Starttag, höchstens 30 Tage. Ein manuelles Gehen am selben Tag führt zu `excluded = true`. Details stehen in Aufgabe 29 unter „Klärung“.

**D-97 Umsetzung Schritte-Sync** (Opus, B11, 2026-12-09). Ergänzt D-96.
Der Gehen-Typ hat `hcExerciseType = 79` (WALKING). Neue Datenbanken bekommen ihn über den Seed, bestehende finden den Start-Typ „Gehen“ über die feste Seed-Id, deshalb gibt es keine Migration. Schritte-Einträge haben in der Liste nur den Schalter „Zählt mit“ und lassen sich nicht bearbeiten oder löschen, weil der nächste Sync sie neu anlegen würde. Ausgeschlossene Einträge bleiben ohne kcal sichtbar. Gesynct wird bei jedem Start oder Resume der App, nach erteilter Berechtigung und nach einer Sockeländerung, seriell über einen Mutex. Fehler werden still verworfen. Ein importierter Sockel wird auf 0–10000 im 500er-Raster begrenzt. Manifest, Datenschutz-Activity und Verbinden-Button liegen in `:app`.

**D-98 Schritte-Einträge speichern ihre Schrittzahl** (Nutzerwunsch vom 2026-12-09, nach dem Test von B11). Ändert D-96 und D-97.
`ActivityEntry.steps` (nullable, DB v4) enthält die Tagesschritte von Schritte-Einträgen. Die Liste zeigt „8.234 Schritte · Health Connect“, Minuten erscheinen nur intern für die kcal. Eine Sockeländerung wirkt nur auf heute: Für gestern bleibt der alte Sockel, und nachgelieferte Schritte erhöhen die Dauer um round(neu/100) − round(alt/100). Die Migration 3→4 löscht die vorhandenen Schritte-Einträge, und der nächste Sync legt sie neu an. Das Feld steht im JSON-Backup (optional), nicht in der CSV.

**D-99 Schritte nur von Google Fit** (Nutzerentscheidung vom 2026-12-09, nach dem Test von B11). Ergänzt D-96.
Health Connect bekommt Schritte von Google Fit und vom Schrittzähler des Pixels. Das Pixel zählt Radfahren als Schritte (Beispiel an einem Tag: Health Connect 4132, Fit 1817). Die Priorität von Health Connect bereinigt nur zeitliche Überschneidungen. `aggregate` filtert deshalb per `dataOriginFilter` auf `com.google.android.apps.fitness`. Ohne Fit kommen keine Schritte an. Die Migration 4→5 löscht die alten Schritte-Einträge mit gemischten Quellen, der nächste Sync legt sie neu an. Den Sockel justiert der Nutzer nach einigen Tagen bei Bedarf nach.

**D-100 Gamification (Klärung Aufgabe 30)** (2026-12-09; Nutzerentscheidungen sind markiert, den Rest hat Opus nach D-74 festgelegt). Ersetzt den Modulvorschlag aus D-4 und die Teilaufgabe 30d. Details: `docs/gamification.md`, Aufgaben 30a–30c.
Nutzer: Der aktuelle Stand reicht, keine Verlaufsseite. UNGÜLTIGE Tage setzen die Serie fort. Tagesziel erreicht = ABGESCHLOSSEN und −500 ≤ Bilanz ≤ −0,8 · Zieldefizit (Vorschlag bestätigt). Ton locker, etwas feierlich und abwechslungsreich, mit Beispielsätzen. Anzeige als Dashboard-Karte „Dranbleiben“ und als Tagesleiste Mo–So in den Wochenkarten (Wochentag, Pfeil, kcal; Blättern durch Scrollen, Tipp auf einen Tag öffnet den Tagescheck). Keine Punkte, Level, Ranglisten, Push oder gespeicherten Erfolge.
Opus: Alles wird aus `DaySummary` abgeleitet und nichts gespeichert, die Statistik bleibt unverändert. „Eingetragen“ = ABGESCHLOSSEN oder UNGÜLTIG. Die Serie endet gestern, heute zählt nicht mit und bricht nicht ab; ist gestern OFFEN und vorgestern eingetragen, zeigt die Karte „Serie wartet“ und lädt zum Nachtragen ein. „Woche gepflegt“ = eingetragene Tage ≥ min(5, Tage ab Starttag), angezeigt im Dashboard (laufende Woche) und als Plakette auf allen Wochenkarten (abgelaufene Wochen komplett, auch die erste Teilwoche). Kategorien für Gestern-Zeile und Kalender: Ziel, leicht im Minus, ausgeglichen, kleines Plus (bis +200 kcal), Überschuss (über +200, nur hier der „Cheatday“-Text), sehr großes Defizit (< −500), ungültig; die letzten beiden bekommen nie Lob oder Belohnung. Je Situation 3–5 Textvarianten, Auswahl `(Tag.toEpochDay() + Situations-Index) mod Anzahl`. Farben der Leiste sind Theme-Tokens in `core-ui`, Pfeile und `contentDescription` tragen die Aussage zusätzlich. Die frühere Teilaufgabe 30d (Snackbar nach dem Tagesabschluss) entfällt seit D-81 und geht in 30b auf. Kein Modul `feature-gamification`: Die Leiste gehört in die `WeekCard` von `feature-dashboard`, Features nutzen sich nicht gegenseitig, ein eigenes Modul brächte nur Gradle- und Slot-Verdrahtung. Die Regeln liegen in `core-domain` (`domain/gamification`, `AchievementRules`), die Oberfläche in `feature-dashboard` (Paket `gamification`).

**D-101 Klärung Tagescheck und Getränke (B13)** (2026-12-09; Nutzerentscheidungen sind markiert, den Rest hat Opus nach D-74 festgelegt). Ändert D-75 (Getränke nur im Tagescheck) und D-78 (Tagescheck-Getränke). Details: Aufgaben 32–34.
Nutzer: Der Tagescheck-Kopf ist ein Ring (Füllung Zufuhr/Verbrauch) mit der Bilanz groß und fett in der Mitte, daneben Zufuhr und Verbrauch, größere Schriften. Mahlzeiten, Aktivitäten und Getränke haben Überschrift links und kcal-Summe rechts. Getränke im Tagescheck behalten ihre Karten mit Mengen-Knöpfen, dazu der Knopf „Getränk ergänzen“, der den Mahlzeiten-Tab im Reiter „Getränke“ öffnet. Der Mahlzeiten-Tab hat die Reiter Manuell, Liste, Foto, Getränke; Barcode ist kein Reiter mehr, sondern ein Knopf im Foto-Reiter. Das Dashboard hat „Getränk erfassen“. Jeder Mengen-Knopf zeigt, wie oft er je Tag getippt wurde; das Zählerfeld (`IntakeEntry.drinkTaps`, Room v6, JSON-Export, nicht CSV) ist freigegeben (D-52).
Opus: Über 100 % zeichnet der Ring den Überschuss als zweiten Bogen in `surplus`-Farbe; die Bilanzfarbe folgt `docs/gamification.md` 3.2, heute zählt die Live-Bilanz. Getränke stehen nicht mehr in der Mahlzeiten-Liste, Mahlzeiten + Getränke = Zufuhr, die Aktivitäten-Summe ist `activityKcal` gerundet. Eine gemeinsame Karte für Tagescheck und Reiter, `BalanceRing` in `core-ui`. Der Zähler ist eine reine Funktion in `core-domain` (`DrinkTapCounts`); er steigt nur, wenn sich die Liter ändern (10-l-Deckel), Liter bleiben die Wahrheit für kcal.

**D-102 Schloss am Gesamtgewicht** (Nutzeridee vom 2026-12-09, von Opus statt „Alle sperren“ übernommen). Ändert D-58 (R1–R4).
Das Gesamtgewicht G hat ein eigenes Schloss, bei jedem Öffnen geschlossen und nicht gespeichert. Geschlossen gilt D-58 unverändert. Offen ändert eine Zutat nur sich selbst und G um die Differenz (G = Σ), die anderen Zutaten bleiben, R2 (Kappung) entfällt, die Zutat wird wie in R1 gesperrt. Die Direkteingabe von G bleibt R4. Gilt auch für die Nachbearbeitung gespeicherter Foto-Einträge (26c). Umsetzung: `MealComposition.totalOpen` (Aufgabe 35).

**D-103 Umsetzung B13** (2026-12-09, Opus). Ergänzt D-101.
Ring-Texte („kcal“, „Bilanz“, Beschreibung) liegen in `core-ui`; in der Ringmitte ist „kcal“ kleiner als die Zahl, damit „−1.250 kcal“ passt. `SectionHeader` liegt in `core-ui` (Tagescheck und Getränke-Slot). Ein Tipp am 10-l-Deckel erzeugt weder Zähler noch Undo-Schritt. Der Reiter Getränke kommt als Slot `drinksTab` aus `IntakeGraph` in `IntakeScreen`. Dashboard „Getränk erfassen“ nutzt `navigateToTab(IntakeRoute(null, DRINKS))`; ein Tipp auf den Tab zeigt weiter die Wurzel (Reiter Manuell). Export schreibt `drinkTaps` nur bei nicht leeren Zählern.

**D-104 Gerichte mit Bestandteilen** (Nutzerwunsch vom 2026-12-09, Klärung zu Beginn von B14; Nutzerentscheidungen sind markiert, den Rest hat Opus entschieden). Ändert D-90 und D-91.
Ein Gericht speichert optional seine `MealComposition`, sodass es dauerhaft mit Bestandteilen sichtbar und änderbar bleibt. Tageseinträge sind weiterhin Kopien. Eine Änderung am Gericht wirkt nur auf künftige Einträge, vergangene Tage bleiben unverändert. Nutzerentscheidungen: (1) Wird ein Gericht mit Bestandteilen dem Tag hinzugefügt, bekommt der Eintrag eine eigene Kopie der Bestandteile (Quelle DISH). Er öffnet wie ein Foto-Eintrag den Vorschlag. (2) Gerichte mit Bestandteilen lassen sich auch ohne Foto anlegen bzw. ein einfaches Gericht lässt sich ergänzen: Der Gericht-Dialog bekommt „Mit Bestandteilen bearbeiten“, das die Gericht-Seite öffnet, und Zutaten kommen über die BLS-Suche bzw. einen eigenen Wert dazu. (3) Bei „Zur Gerichteliste“ aus dem Foto-Vorschlag mit einem schon vorhandenen Namen fragt die App „Gericht ersetzen?“. Ersetzen übernimmt kcal und Bestandteile, Id und `lastUsedAt` bleiben. Opus: Beim Speichern ins Gericht wird die Komposition neu verankert (`rebased()`: Grundlage für Regler und „Zurücksetzen“ ist der gespeicherte Stand, ohne Sperren, MEDIUM, Schloss am Gesamtgewicht zu). Fallback-Kompositionen ohne Bestandteile werden nicht gespeichert. Barcode-Karte und einfacher Bearbeiten-Dialog (D-93) übernehmen weiter nur Name und kcal, ohne Ersetzen-Frage. Das Stift-Symbol an einem Gericht mit Bestandteilen öffnet direkt die Gericht-Seite. Löschen geht dort mit Bestätigung, Einträge behalten ihre Kopie. Room v7 (Spalte `dish.composition`), JSON-Backup mit optionalem Feld `composition` am Gericht (Schema v1), nicht in der CSV. Das Kamera-Symbol bleibt nur bei Foto-Einträgen.

**D-105 Umsetzung B14** (2026-12-09, Opus). Ergänzt D-102 und D-104. „Zutat hinzufügen“ fragt erst nach dem Lebensmittel, dann nach der Menge: Die Suche steht oben, das Gramm-Feld darunter, und eine Wahl ohne Gramm wird markiert und mit Done oder „Hinzufügen“ ergänzt.
`SaveDish` hat die Parameter `composition` und `replace`. Die Komposition wird nur gespeichert, wenn sie editierbar und nicht leer ist, und „Ersetzen“ sucht das gleichnamige Gericht ohne Beachtung der Groß- und Kleinschreibung. Ein einfaches Gericht öffnet auf der Gericht-Seite mit leerer Komposition, ohne den alten kcal-Wert. Speichern geht erst nach dem ersten Bestandteil. Die Gerichteliste zeigt bei Gerichten mit Bestandteilen eine kleine Zeile „mit Bestandteilen“. Bei einem neuen Gericht gibt es kein „Löschen“. `DishAddResult` hat zusätzlich REPLACED und INVALID.
Korrektur nach Nutzertest: Der Gericht-Dialog hat sein Layout wie D-93 (Zeile unter den Feldern: „Löschen“ links, „Mit Zutaten“ rechts, Buttons nur Speichern/Abbrechen). Die UI nennt Bestandteile „Zutaten“ (Code-Bezeichner unverändert). Im Modus „Manuell“ öffnet „Mit Zutaten erfassen“ die Zutaten-Seite (`PhotoGraphRoute.manualMode`) und speichert einen MANUAL-Eintrag mit Komposition, der beim Antippen den Vorschlag wieder öffnet; `AddManualIntake` und `UpdatePhotoIntake` behalten die Komposition bei jeder Quelle außer DRINK.

**D-106 Klärung Getränke und Katalogsuche (B15)** (2026-12-10; Nutzerentscheidungen sind markiert, den Rest hat Opus festgelegt). Ändert D-78 (Mengen, kcal-Grenze). Details: Aufgaben 37 und 38.
Nutzer: kcal/l 1..9000, neue Schnellmenge 20 ml (keine 40 ml), Katalogsuche im Getränke-Dialog nur über die BLS-Gruppen N und P, Komposita-Suche bleibt bei Wortanfängen, mehr Treffer mit Scrollen. FDDB wird nicht genutzt (keine offene Schnittstelle).
Opus: kcal/l = round(kcal/100 g × 10) ohne Dichtekorrektur, keine gespeicherte Verknüpfung zum Katalog; Suche bis 200 Treffer in einer LazyColumn mit Hinweis bei vollem Limit, bestMatch bleibt bei 50 Kandidaten.

**D-107 Klärung Heute-Seite (B16)** (2026-12-10; Nutzerentscheidungen sind markiert, den Rest hat Opus festgelegt). Ändert D-100 (Karte „Dranbleiben“) und die Dashboard-Anzeige aus Aufgabe 14. Details: Aufgaben 39 und 40.
Nutzer: „Noch X bis zum Ziel“ / „über dem Budget“ entfällt (die App soll nicht dazu drängen, bis zum Ziel aufzuessen). Tag und Woche als Halbkreise in einer Karte nebeneinander, die Woche groß (ca. 60 %), der Tag klein (ca. 40 %). Die Woche ist ein Fächer aus 7 Segmenten Mo–So, der Tag ein Regenbogen mit Bändern (eine Farbe je Größe), bewusst anders als der Vollring im Tagescheck. „Dranbleiben“ heißt „Streak“ und wird grafisch: Zahl, Fortschrittsbalken mit Zielflagge, Kette der letzten 7 Tage. Es bleibt genau eine kurze Textzeile (Gestern-Bewertung bzw. Nachtrag-Hinweis, die vorhandenen Texte `dashboard_streak_*`). Der Tagescheck wird optisch von den Erfassen-Knöpfen abgesetzt, aber mit ihnen gruppiert. Kein Mockup vorab, Test direkt auf dem Pixel.
Opus: Hauptzahl des Tages ist die Bilanz (Farbe wie Tagescheck, `BalanceTone`). Keine Zielmarke auf dem Tagesbogen. Tagesbogen: Außenband Verbrauch zweifarbig (Grundanteil `tdee − activityKcal`, daran Aktivitätsanteil in hellerer Farbe), Innenband Zufuhr, gemeinsame Skala `max(tdee, intake)`. Der Satz „Aktivitäten erhöhen den Verbrauch“ entfällt. Wochenfächer: Farbe je Tag wie die Tagesleiste (`DayCell`, docs/gamification.md 3.2), radiale Füllung `clamp(|Bilanz| / (2 × Zieldefizit), 0.15, 1)`, offene/künftige Tage nur als Umriss, heute mit Rand (Live-Bilanz). Unter dem Fächer ⌀/Tag und „x von n Tagen“ bzw. „zu wenig Daten“. Tipp auf den Tag öffnet den Tagescheck, auf die Woche die Wochenauswertung. Streak-Marken 3 · 7 · 14 · 30 · 50 · 100, danach alle 100 Tage (`AchievementRules.nextMilestone`), die Plakette „3 Tage am Stück“ geht in der Flagge auf, „Woche gepflegt“ bleibt als kleiner Chip. In der Kette ist heute ein leerer Umriss, ein offener Gestern-Punkt gestrichelt und antippbar (Nachtrag). Reihenfolge der Seite: Hinweise (offene Vortage, Gewicht, Benachrichtigung) → Bögen → Streak → Erfassen-Gruppe (eine Karte, drei Symbol-Knöpfe Mahlzeit/Aktivität/Getränk nebeneinander, Trennlinie, darunter „Tagescheck“ als flacher Knopf über die volle Breite). Farben als Tokens in `core-ui` (StatusColors bzw. neue `GaugeColors`), die Zahl trägt immer die Aussage, nie die Farbe allein; jede Grafik hat eine `contentDescription`.

**D-108 Umsetzung Aufgabe 39** (2026-12-10, Opus). Ergänzt D-107. Bandfarben als `GaugeColors` (core-ui, hell/dunkel): Grund blau, Aktivität hellcyan, Zufuhr orange. Der Tagesbogen ist (nach Nutzertest) ein Vollkreis aus zwei Ringen ab 12 Uhr; im Kreis stehen die Bilanz (fett, ohne Einheit) und „von <Verbrauch>“, die Zeilen Zufuhr/Verbrauch entfallen. Heute im Fächer: ohne Einträge nur Umriss mit Rand, sonst Farbe aus `balanceTone` (dafür `todayInvalid` im Zustand). `DayBudget` (Restbudget) entfällt, da ungenutzt. `dayCellColor` ist die gemeinsame Farbzuordnung von Tagesleiste und Fächer.

**D-109 Umsetzung Aufgabe 40** (2026-12-10, Opus). Ergänzt D-107. Marken als `AchievementRules.STREAK_MILESTONES` + `nextMilestone`/`previousMilestone`; `STREAK_BADGE_DAYS`/`showsStreakBadge` entfallen. Die eine Textzeile: wartet die Serie → Nachtrag-Text, sonst Gestern-Text, sonst Serien-Text (die Serien-Texte „x Tage in Folge“ erscheinen damit nur noch ohne Gestern-Eintrag, die Zahl zeigt die Grafik). Kette immer Montag bis Sonntag der laufenden logischen Woche (Tage vor dem Starttag gestrichelt, Zukunft blass, beide nicht antippbar), jeder vergangene Punkt ab dem Starttag und heute öffnet seinen Tagescheck, die Textzeile ist nach dem Nutzertest nicht mehr antippbar, Wochentagskürzel darunter. Flamme in `tertiary`, Flagge in `primary`. Eigene Vector-Drawables in feature-dashboard (keine Icon-Bibliothek). Die Strings `dashboard_add_*` tragen jetzt die Kurzlabels; „Tagescheck“ erscheint in der Erfassen-Karte nur mit geladenem Inhalt. Nach dem Nutzertest: Kreis-Bilanz in `titleLarge`, „von …“ in `bodySmall` (wie Zahl und Unterzeile des Wochenfächers). Tageskreis mit runden Enden wie der Tagescheck-Ring (geschlossener Ring ohne). Der Tagescheck-Ring zeigt die Zufuhr in `GaugeColors.intake` (orange) statt `primary`, damit Zufuhr auf beiden Seiten gleich aussieht; Überschuss bleibt `surplus`.

**D-110 Getränke-Favoriten** (2026-12-11, Nutzer + Opus). Ändert D-101 (der Reiter zeigt nicht mehr alle Typen). Der Getränke-Reiter zeigt die Favoriten, die Tageseinträge und die über „Getränk hinzufügen“ gewählten Getränke. Das Sheet listet die übrigen Typen alphabetisch mit Suche, ein Tipp fügt die Karte mit 0 l hinzu (verschwindet ohne Menge beim Tageswechsel). Favorit setzt man nur in „Getränke verwalten“ (Stern in der Zeile, Schalter im Dialog, neue Getränke standardmäßig an). Bestehende Getränke und Seeds sind keine Favoriten. `DrinkType.favorite`, Room v8, JSON-Backup mit Standard false, nicht in der CSV. Tagescheck unverändert. „Getränke verwalten“ wird ein OutlinedButton in voller Breite, „Getränk hinzufügen“ ein Button darüber. Aufgabe 41, Block B17.

**D-111 Start statt Heute, Wochennummer, Gemini-Standard** (2026-12-11, Nutzer + Opus). Der erste Tab heißt „Start“, der Seitentitel „Kilocoach – Woche i“ (i = ISO-Woche seit dem Starttag, Startwoche = 1, Teilwoche zählt wie D-61; `LogicalWeek.numberSinceStart`); solange das Dashboard lädt, steht nur „Kilocoach“. Gemini-Standard ist jetzt `gemini-3.5-flash-lite` (kostenlos, ersetzt `gemini-3.8-flash` aus D-87). Gilt nur für die Startliste: wer die Modellliste schon geändert hat, behält seine gespeicherte Liste (keine Migration, weniger Code).

**D-112 Einfaches Gericht behält seine kcal auf der Zutaten-Seite** (2026-12-11, Nutzer + Opus). Ändert D-105 („ohne den alten kcal-Wert“). „Mit Zutaten“ im Gericht-Dialog öffnet die Gericht-Seite mit leerer Zutatenliste, aber mit den bisherigen kcal des Gerichts als Override. Mit der ersten Zutat rechnet die Seite die kcal aus den Zutaten (der Override verfällt wie bei jeder Änderung). Speichern ohne Zutaten lässt das Gericht einfach (keine Komposition, kcal unverändert). Nutzerbefund: Vorher wirkten Gericht-Daten beim Öffnen gelöscht (0 kcal).

**D-113 Klärung Mahlzeiten/Aktivitäten-Feinschliff (B19, B20)** (2026-12-13; Nutzerentscheidungen sind markiert, den Rest hat Opus festgelegt). Ändert D-91 (Symbole), D-110 sinngemäß für Gerichte, ersetzt [A2]/[A3] (Rad über km, Hallensport kcal/h). Details: Aufgaben 42–45.
Nutzer: Mahlzeiten mit Titel wie Aktivitäten. Unter dem Datum ein Link zum Tagescheck. Gleiche Datumsleiste ‹ › auf allen drei Seiten. „Summe“ heißt „Tagessumme“. Ein + je Zeile für den Nachschlag (mit Zutaten: Vorschlag mit Klein/Mittel/Groß als neuer Eintrag, ohne Zutaten: Dialog mit Name/kcal). Das Kamera-Symbol bleibt über die Gerichteliste erhalten, manuelle Einträge bekommen ein Zettel-Symbol. Gerichte-Favoriten wie bei den Getränken (Liste = Favoriten alphabetisch, „Gericht hinzufügen“-Sheet mit Suche, Stern in der Zeile, nach dem Update keine Favoriten, neue Gerichte Favorit). Aktivitäten nur noch über MET und Minuten, Hallensport entfällt (keine Einträge), Erklärtext im Typ-Dialog.
Opus: `DayNavigator`/`DayPickerDialog` in core-ui; der Link führt per Pop zurück, wenn man aus dem Tagescheck desselben Tages kommt. `Dish.origin` (MANUAL/PHOTO/BARCODE, Migration: mit Zutaten → PHOTO) und `Dish.favorite` in einer Migration Room v9. Symbol am Eintrag aus der Quelle, bei DISH aus der Herkunft des Gerichts (kein neues Feld am Eintrag). Barcode- und Glas-Symbol für BARCODE/DRINK, Getränke ohne +. Nachschlag kopiert Quelle, `dishId` und Komposition. Radfahren-Seed wird „Radfahren 20 km/h“ (MET 8), alte Radeinträge behalten Dauer und km. Room v10 entfernt Hallensport (falls doch benutzt: MET ohne Wert, gesperrt). Erklärtext in Du-Form.

**D-114 Umsetzung B19** (2026-12-13, Opus). Der Tagescheck legt den gezeigten Tag im SavedStateHandle ab (`DAY_CHECK_SHOWN_DATE_KEY`), damit „Zum Tagescheck“ auch nach Pfeilen richtig zurückpoppt. `DayPickerDialog` nimmt `min` als nullable (Starttag kann fehlen). Nachschlag (`RepeatIntake`) behält den Tag des Originals. Das + ist ein eigenes Drawable `ic_add` (keine material-icons). Ein „Zur Gerichteliste“ aus einer Kopie bekommt die Herkunft aus der Quelle des Eintrags (DISH → MANUAL). Sheet-Zustand von „Gericht hinzufügen“ liegt in der UI, der Suchtext im ViewModel und wird beim Schließen geleert. `sortDishes` entfällt. Nach dem Nutzertest: „Tagescheck“ ist eine umrandete Schaltfläche rechts in der Datumszeile (`DayNavigator`-Slot `trailing`), die Leiste rückt dann nach links.

**D-115 Umsetzung B20** (2026-12-13, Opus). Die Altspalten `kind`/`defaultKm`/`avgSpeedKmh`/`kcalPerHour` bleiben in `ActivityTypeEntity` (gleiche Spaltenreihenfolge, Schema 10 = Schema 9), werden aber nicht gelesen; `kind` wird immer als `'MET'` geschrieben. Migration 9→10 löscht Hallensport nur, wenn er noch `KCAL_PER_HOUR` ist und keine Einträge hat; jeder übrige kcal/h-Typ wird MET ohne Wert (gesperrt). Das Backup schreibt nur noch id, updatedAt, name, met, hcExerciseType; alte Dateien bleiben über `ignoreUnknownKeys` lesbar (kcal/h-Typen hatten dort `met = null`, Rad behält seinen MET). Alte Radeinträge behalten `distanceKm`, auch beim Bearbeiten; neue Einträge haben keine km.
