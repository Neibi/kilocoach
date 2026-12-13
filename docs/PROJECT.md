# Kilocoach – Anforderungen

Private Android-App zur Kalorienbilanz (nicht im Play Store). Ein Nutzer, lokale Daten, kein eigener Server.
Begriffe und Formeln stehen hier **einmal**. Andere Dokumente verweisen nur darauf (Kennung in eckigen Klammern, z. B. [E3]).

## 1 Profil und Energie

- [P1] Profil: Größe (cm), Geburtsjahr, Geschlecht (m/w), aktuelles Gewicht (kg). Mehr fragt die App nicht ab.
- [P2] Das Gewicht im Profil ist die erste Gewichtsmessung. Spätere Änderungen werden als neue Messung gespeichert. Ausnahme Starttag: Eine Änderung korrigiert die Startmessung (D-72).
- [E1] Grundumsatz (BMR) nach Mifflin-St Jeor: 10·kg + 6,25·cm − 5·Alter + 5 (m) bzw. −161 (w).
  Alter = Jahr des logischen Tages − Geburtsjahr. kg = Trendgewicht des Tages [G2].
- [E2] BMI = kg / (m²), angezeigt mit 1 Nachkommastelle.
- [E3] **Gesamtumsatz (TDEE) = BMR × Basisfaktor + Σ Aktivitäts-kcal des Tages.**
  - Der Basisfaktor deckt den Alltag ohne Sport ab und wird **nicht im Onboarding abgefragt**.
    Werte: 1,00–1,60 in 0,05er-Schritten, Standard 1,20 (D-55). Änderbar nur in den Einstellungen. Es gibt keinen eigenen Faktor je Geschlecht.
- [E4] Aktivität netto: kcal = (MET − 1) × BMR/24 × Dauer (h), BMR des Tages nach [E1] (D-54).
- [E5] Mindestzufuhr = BMR − 200 kcal. Fest, nicht änderbar, nicht abschaltbar.
- [E6] Zieldefizit: Schieberegler 100–500 kcal in 25er-Schritten.
  Das Maximum ist dynamisch: min(500, ⌀TDEE der letzten 14 Tage − Mindestzufuhr), abgerundet auf 25.
  Ohne Historie gilt BMR × Basisfaktor. Ist das Maximum < 100, erscheint ein erklärender Hinweis und der Regler ist gesperrt.
- [E7] Erwarteter Verlust in 6 Monaten = Zieldefizit × 182 / 7700 kg, sichtbar als „Schätzung“ gekennzeichnet.
- [E8] Zielgewicht ist optional; es gilt nur eine Untergrenze von BMI 18,5 bei der Profilgröße, nach oben ist es frei (D-73).

## 2 Tag, Woche, Bilanz

- [T1] Logischer Tag: 03:00 bis 03:00 Ortszeit (Gerätezeitzone, Wanduhr, Zeitumstellung beachten). Einträge zwischen 00:00 und 02:59 gehören zum Vortag.
- [T2] Tagesstatus:
  - Der Status wird abgeleitet und nie gespeichert; einen manuellen Abschluss gibt es nicht (D-81).
  - OFFEN: heute, die Zukunft und vergangene Tage ohne Zufuhreintrag.
  - ABGESCHLOSSEN: vergangener Tag mit Einträgen, automatisch ab 03:00 des Folgetags; zählt in der Statistik.
  - UNGÜLTIG: vergangener Tag mit Einträgen, aber Zufuhr < Mindestzufuhr. Zählt nicht und löst einen sachlichen Hinweis aus.
- [T3] OFFENE und UNGÜLTIGE Tage fehlen in Schnitt, Summe und Prognose. Einen ±0-Schalter gibt es nicht.
- [T4] Jeder vergangene Tag ist bearbeitbar. Wird ein Tag ergänzt, wird sein Status neu abgeleitet (ein Tag ohne Einträge wird mit dem ersten Nachtrag ABGESCHLOSSEN bzw. UNGÜLTIG) und die Bilanz neu berechnet.
- [T5] Tagesbilanz = Zufuhr − TDEE (negativ = Defizit).
- [T6] Woche = Kalenderwoche Mo–So aus logischen Tagen (Wechsel Montag 03:00). Die erste Woche ist eine Teilwoche ab dem Starttag.
- [T7] Die Wochenauswertung braucht mindestens 3 abgeschlossene Tage, sonst erscheint „zu wenig Daten“.
  Angezeigt werden ⌀ Tagesbilanz, Summe und „x von n Tagen“ (n = Tage der Woche ab Starttag).
- [T8] Kumuliert seit Start: Soll = Σ Zieldefizit (gültig am jeweiligen Tag) über die abgeschlossenen Tage, Ist = Σ Tagesbilanz, dazu die Differenz. ⌀ und Summe stehen immer nebeneinander.
- [T9] Kontrollbeispiel: Mo −150, Di −120, Mi +30 ergibt ⌀ −80 kcal/Tag und Summe −240 kcal.

## 3 Kalorieneinnahme

- [I1] Hauptmahlzeiten, Snacks und kalorienhaltige Getränke. Ein Eintrag besteht aus Name und kcal, eine Kategorie gibt es nicht. Foto-Einträge speichern zusätzlich ihre Bestandteile (D-90).
- [I2] Vier Eingabewege, umschaltbar mit einem Tipp: Foto, Barcode [I8], Gerichteliste, manuell („Quesadilla, 700 kcal“).
- [I3] Gerichteliste mit festen kcal, jederzeit ergänz- und editierbar. Zuletzt genutzte Gerichte stehen oben.
- [I4] Foto: Die KI erkennt die Bestandteile und schätzt ihr Gewicht (D-56). Die kcal/100 g kommen aus dem BLS, ersatzweise von der KI (D-59).
  Es gibt immer einen editierbaren Vorschlag mit Portionsregler klein/mittel/groß auf das Gewicht (D-57) und eine Bearbeiten-Seite für Gesamtgewicht und Bestandteile (D-58).
- [I5] Die KI ist austauschbar: (1) Gemini Nano on-device, (2) OpenRouter (kostenloses Vision-Modell, Modellname konfigurierbar).
  Fehler und Rate-Limits werden freundlich abgefangen. Vor dem Senden an einen externen Anbieter erscheint der Hinweis, dass das Foto übertragen wird.
- [I6] Alle Einträge sind nachträglich korrigier- und löschbar.
- [I7] Getränke werden im Tagescheck in einem Schritt erfasst: Cola, Saft, Bier, Sonstiges, jeweils in Litern (z. B. 0,2 / 1,5).
  Die kcal pro Liter stehen in einer editierbaren Tabelle.
- [I8] Barcode: Verpackte Produkte werden gescannt, die Nährwerte kommen von Open Food Facts, die Menge gibt der Nutzer in Gramm an (D-60).

## 4 Aktivitäten

- [A1] Editierbare Liste fester Aktivitäten mit MET-Werten aus dem Compendium of Physical Activities (2024).
- [A2] Radfahren: Standard 12 km. Dauer = km / Durchschnittsgeschwindigkeit (einstellbar). km sind pro Eintrag änderbar. (ersetzt durch D-113)
- [A3] Hallensport: kcal pro Stunde festlegbar (brutto). Die Dauer ist beim Erfassen editierbar. (ersetzt durch D-113)
  Netto = brutto − BMR/24 pro Stunde, damit dieselbe Netto-Logik wie in [E4] gilt.
- [A4] Mehrere Aktivitäten pro Tag sind möglich.
- [A5] Health Connect: Nur klassifizierte Einheiten (Gehen, Laufen, Radfahren) werden automatisch übernommen und per [E4] berechnet.
  Keine Schritte, kein Grundumsatz, keine Gesamtkalorien. Die Quelle wird pro Eintrag angezeigt.
  Doppelzählung mit manuellen Einträgen wird vermieden (Regel in DECISIONS D-12). Die Tageszuordnung folgt [T1] anhand der Startzeit.

## 5 Gewicht, Trend, Prognose

- [G1] Ziel sind etwa 3 Messungen pro Woche. Erinnert wird durch einen dezenten Dashboard-Hinweis, wenn die letzte Messung ≥ 2 Tage alt ist (keine Push).
- [G2] Trend (EWMA, zeitabhängig): Messungen desselben Tages werden vorher gemittelt. T₀ = w₀.
  Für jede weitere Messung gilt α = 1 − (1 − αₜ)^Δ und Tᵢ = Tᵢ₋₁ + α·(wᵢ − Tᵢ₋₁), mit Δ = Abstand in Tagen und αₜ = 0,1 (benannte Konstante).
  Trendgewicht eines Tages = letzter Trendwert ≤ diesem Tag. Vor der ersten Messung gilt das Profilgewicht.
- [G3] Veränderung pro Woche = (Trend heute − Trend vor 14 Tagen) / 2.
- [G4] Diagramm: Rohmessungen als Punkte, Trend als ruhige Linie, dazu die Linie „erwartet laut Bilanz“. Hauptzahl ist das Trendgewicht.
- [G5] Planprognose aus dem Zieldefizit. Ist-Prognose aus der ⌀ Bilanz der abgeschlossenen Tage der letzten 28 Tage, mit Datum für das Zielgewicht und Bandbreite. Beide sind als Schätzung gekennzeichnet.
- [G6] *Entfällt (D-73): kein Abweichungshinweis, keine Schwellen-Einstellung; der Nutzer liest den Trend selbst ab.* Ursprünglich: Weichen „erwartet“ und Trend an mindestens 21 Tagen in Folge um mehr als den Schwellenwert ab (Einstellung, Standard 1,0 kg), erscheint ein neutraler Hinweis auf mögliche Ursachen.
- [G7] Kalibrierungsvorschlag für den Basisfaktor: nur bei ≥ 28 Tagen Daten mit ≥ 70 % abgeschlossenen Tagen. Er wird nie automatisch übernommen.
  Er liegt im Bereich des Basisfaktors 1,00–1,60 und kann ihn damit auch senken (D-55).

## 6 Erinnerung (Abend-Push)

- [N1] Täglich gegen 22:00 (±10 min genügen), unabhängig vom Tagesende.
- [N2] Die Push ist eine reine Erinnerung („Hast du heute alles eingetragen?“) und erscheint bei eingeschalteter Erinnerung immer, ohne Statusprüfung (D-81).
  Die einzige Aktion „Ergänzen“ und Tippen auf die Benachrichtigung öffnen den Tagescheck von heute.
- [N3] Die Push übersteht Neustart, Zeitumstellung und Akku-Optimierung. Ab Android 13 wird die Benachrichtigungsberechtigung abgefragt.
- [N4] Vergangene Tage ohne Einträge erscheinen als dezenter Hinweis im Dashboard. Eine zweite Push gibt es nicht.

## 7 Daten

- [D1] Lokale Speicherung (Room und DataStore). Der API-Key liegt verschlüsselt (Keystore) und nie in Code, Git oder Export.
- [D2] JSON-Backup mit Schema-Version: Profil, Einträge, Gerichte, Aktivitäten(-typen), Getränketabelle, Gewichte, Tagesstatus, Einstellungen. Ohne API-Key.
- [D3] CSV-Export: Tage, Mahlzeiten, Gewichte.
- [D4] JSON-Import mit Validierung und Vorschau, Modus „Ersetzen“ oder „Zusammenführen“ (Konfliktregel D-11).
  Vorher wird automatisch ein Sicherheits-Backup angelegt. Ältere Schema-Versionen werden migriert.
- [D5] Datensparsamkeit (D-52): nur die Daten aus [P1] und den Einträgen. Kein Tracking, keine Analyse- oder Absturzdienste.
  Netzwerk nur für die KI-Schätzung und die Barcode-Abfrage, jeweils auf ausdrücklichen Wunsch, Fotos werden verkleinert, ohne Metadaten gesendet und nicht gespeichert.
  Health Connect nur lesend und nur ExerciseSessions. Keine personenbezogenen Werte in Logs.

## 8 Bedienung

- [U1] Wenige Eingaben, flache Navigation, wenig Bildschirmzeit.
- [U2] Keine Einstellungen oder Schalter, die hier nicht verlangt sind.
- [U3] UI auf Deutsch, metrische Einheiten.
- [U4] Später prüfen: Homescreen-Widget bzw. Schnellkachel (Kamera direkt, letztes Gericht erneut eintragen).
- [U5] Gamification (nach dem MVP): Streaks, Datenpflege, Tagesziel erreicht, Dreitage-Streak, leicht negative Wochen. Keine Belohnung für extreme Defizite, dezent und ohne Druck.
