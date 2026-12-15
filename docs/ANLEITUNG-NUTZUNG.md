# Kilocoach – Nutzungsanleitung

Diese Anleitung erklärt, wie du Kilocoach im Alltag benutzt. Du brauchst dafür kein Technikwissen. Wie du die App auf dein Handy bekommst, steht in der [Bau-Anleitung](ANLEITUNG-BUILD.md).

Die Namen von Tabs, Knöpfen und Karten stehen hier in „Anführungszeichen“, genau so, wie du sie in der App siehst.

## Inhaltsverzeichnis

1. [Was die App macht](#1-was-die-app-macht)
2. [Erster Start und Profil anlegen](#2-erster-start-und-profil-anlegen)
3. [Navigation: die Tabs und „Mehr“](#3-navigation-die-tabs-und-mehr)
4. [Das Start-Dashboard](#4-das-start-dashboard)
5. [Mahlzeiten erfassen](#5-mahlzeiten-erfassen)
6. [Getränke](#6-getränke)
7. [Aktivitäten](#7-aktivitäten)
8. [Gewicht](#8-gewicht)
9. [Der Tagescheck](#9-der-tagescheck)
10. [Einstellungen](#10-einstellungen)
11. [Häufige Fragen und Tipps](#11-häufige-fragen-und-tipps)

---

## 1. Was die App macht

Kilocoach rechnet für jeden Tag aus, ob du mehr oder weniger gegessen hast, als dein Körper verbraucht. Das Ergebnis heißt **Bilanz**.

- **Verbrauch** = Grundumsatz × Basisfaktor + Aktivitäten
  - Der **Grundumsatz** ist die Energie, die dein Körper in Ruhe braucht. Die App berechnet ihn aus Größe, Alter, Geschlecht und deinem Trendgewicht.
  - Der **Basisfaktor** deckt deinen normalen Alltag ab, also alles außer Sport.
  - **Aktivitäten** sind Sport und Bewegung, die du einträgst (oder die aus deinen Schritten kommen).
- **Zufuhr** = alles, was du isst und trinkst.
- **Bilanz** = Zufuhr minus Verbrauch.
  - Ein **Minus** (zum Beispiel −300 kcal) heißt: Du hast weniger gegessen, als du verbraucht hast. Das ist ein **Defizit**.
  - Ein **Plus** heißt: Du hast mehr gegessen als verbraucht. Das ist ein **Überschuss**.

Dazu kommen:

- Ein **Wochenziel**: das Zieldefizit pro Tag, das du dir selbst setzt.
- Ein **Gewichtstrend**: eine ruhige Linie durch deine Messungen, die Schwankungen von Tag zu Tag glättet.
- Eine **Prognose**, wann du dein Zielgewicht erreichen könntest. Sie ist immer nur eine Schätzung.

**Deine Daten bleiben auf deinem Gerät.** Es gibt kein Konto und keine Cloud. Nur in zwei Fällen geht etwas ins Internet, und nur wenn du es ausdrücklich auslöst:

- Bei der **Foto-Schätzung** mit einem Online-Modell (OpenRouter oder Gemini) wird das verkleinerte Foto an den Anbieter geschickt. Das Foto wird nicht in der App gespeichert.
- Beim **Barcode-Scan** wird die Nummer des Barcodes an Open Food Facts geschickt.

Die App ersetzt keine ärztliche oder ernährungsfachliche Beratung.

---

## 2. Erster Start und Profil anlegen

Beim ersten Start erscheint der Bildschirm **„Willkommen bei Kilocoach“**. Vier Angaben genügen. Daraus berechnet die App deinen Grundumsatz.

**So legst du dein Profil an:**

1. Gib deine **Größe (cm)** ein.
2. Gib dein **Geburtsjahr** ein.
3. Wähle dein **Geschlecht**: „männlich“ oder „weiblich“.
4. Gib dein aktuelles **Gewicht (kg)** ein. Ein Komma ist erlaubt, zum Beispiel 80,5.
5. Tippe auf **„Weiter“**. Der Knopf ist erst aktiv, wenn alle Angaben gültig sind.

| Feld | Erlaubt | Was es bewirkt |
|---|---|---|
| Größe (cm) | 120 bis 230 | Geht in den Grundumsatz und in die Untergrenze des Zielgewichts ein. |
| Geburtsjahr | So, dass du zwischen 14 und 100 Jahre alt bist | Das Alter geht in den Grundumsatz ein. |
| Geschlecht | männlich oder weiblich | Geht in den Grundumsatz ein. |
| Gewicht (kg) | 30 bis 300 | Wird deine erste Gewichtsmessung und dein Startgewicht. |

**Was beim Speichern passiert:**

- Der heutige Tag wird dein **Starttag**. Die Auswertungen beginnen an diesem Tag.
- Dein Gewicht wird als erste Messung gespeichert.
- Der **Basisfaktor** startet bei 1,20.
- Das **Zieldefizit** startet bei 300 kcal pro Tag. Ist der Spielraum zu klein, startet es bei 0. Mehr dazu in Abschnitt 10.

Direkt danach kann die App fragen, ob sie dir Benachrichtigungen schicken darf (siehe Abschnitt 10, „Abend-Erinnerung“).

**Profil später ändern:** Öffne „Mehr“ und dann „Profil“. Dort tippst du auf „Bearbeiten“. Du kannst Größe, Geburtsjahr und Geschlecht ändern. Das Gewicht änderst du nicht im Profil, sondern über den Tab „Gewicht“ (Abschnitt 8).

Im „Profil“ siehst du außerdem:

- die Werte, die du eingegeben hast (Größe, Geburtsjahr mit Alter, Geschlecht),
- „Ist“: dein letztes gemessenes Gewicht mit BMI,
- „Trend“: dein Trendgewicht,
- „Grundumsatz (Berechnungsbasis, aus Trend)“,
- „Startgewicht“ mit dem Datum.

Gibt es noch keine Messung, steht dort „Noch keine Gewichtsmessung vorhanden.“

---

## 3. Navigation: die Tabs und „Mehr“

Unten in der App siehst du fünf Tabs:

| Tab | Wofür |
|---|---|
| **Start** | Dein Dashboard mit Wochenfächer, Tagesringen, Streak und den Schnellzugriffen. |
| **Mahlzeiten** | Essen und Getränke eintragen. |
| **Aktivitäten** | Sport und Bewegung eintragen. |
| **Gewicht** | Messungen, Trend, Diagramm und Prognose. |
| **Mehr** | Eine Liste mit „Profil“, „Zielmarke“ und „Einstellungen“. |

Gut zu wissen:

- Ein Tipp auf einen Tab zeigt immer dessen erste Seite. „Mehr“ öffnet also immer die Liste.
- Die Zurück-Taste führt aus jedem Tab zu „Start“. Auf „Start“ beendet sie die App.
- In „Mahlzeiten“ und „Aktivitäten“ gibt es oben eine Datumszeile mit Pfeilen (siehe Abschnitt 9). So trägst du auch für frühere Tage etwas ein.

**Was hinter „Mehr“ steckt:**

- **„Profil“**: deine Angaben aus Abschnitt 2.
- **„Zielmarke“**: Zieldefizit und Zielgewicht (siehe Abschnitt 10).
- **„Einstellungen“**: alle weiteren Optionen (siehe Abschnitt 10).

---

## 4. Das Start-Dashboard

Der Tab „Start“ hat oben den Titel **„Kilocoach – Woche 3“**. Die Zahl zählt die Wochen seit deinem Starttag. Die erste Woche ist „Woche 1“.

Von oben nach unten kann das Dashboard diese Teile zeigen. Einige Hinweise erscheinen nur, wenn sie nötig sind.

### 4.1 Hinweis „Vortage ohne Einträge“

Hast du an früheren Tagen nichts eingetragen, steht hier zum Beispiel „2 Vortage ohne Einträge“. Ein Tipp öffnet den **Tagescheck** des ältesten Tages ohne Einträge. Dort kannst du alles nachtragen.

### 4.2 Hinweis „Gewicht eintragen“

Liegt deine letzte Messung **2 Tage oder länger** zurück, erscheint eine Karte, zum Beispiel „Letzte Messung vor 3 Tagen“. Der Knopf **„Gewicht eintragen“** bringt dich zum Tab „Gewicht“. Hast du noch nie gemessen, zählt der Tag, an dem du dein Profil angelegt hast.

Etwa drei Messungen pro Woche sind ein gutes Ziel.

### 4.3 Hinweis zu Benachrichtigungen

Ist die Abend-Erinnerung eingeschaltet, aber Android blockiert Benachrichtigungen, steht hier: „Benachrichtigungen sind ausgeschaltet. Die Abend-Erinnerung erscheint nicht.“ Der Knopf **„Einstellungen öffnen“** führt dich zu den Android-Einstellungen der App.

### 4.4 Karte mit Wochenfächer und Tagesringen

Diese Karte hat zwei Hälften.

**Links: „Diese Woche“ (der Wochenfächer)**

Der Fächer ist ein Halbkreis aus sieben Stücken: Mo, Di, Mi, Do, Fr, Sa, So.

- **Farbe eines Stücks** zeigt die Bilanz des Tages:
  - **Grün**: Defizit (Bilanz unter 0).
  - **Rot**: Überschuss (Bilanz über 0). Rot heißt hier nur „mehr gegessen als verbraucht“, nicht „schlecht“.
  - **Normale Textfarbe**: genau ±0.
  - **Grau**: ungültiger Tag oder ein sehr großes Defizit (mehr als 500 kcal unter dem Verbrauch).
- **Füllung eines Stücks**: Je größer die Bilanz (egal ob Plus oder Minus), desto weiter ist das Stück von innen nach außen gefüllt. Ein Defizit in Höhe des doppelten Zieldefizits füllt das Stück ganz. Es ist immer ein kleiner Rest gefüllt, damit man die Farbe sieht.
- **Nur ein Umriss**: Der Tag ist noch offen. Das gilt für künftige Tage und für vergangene Tage ohne Einträge.
- **Dicker Rand**: Das ist heute. Das Stück zeigt die aktuelle Bilanz von heute. Ohne Einträge bleibt es ein Umriss.

Unter dem Fächer stehen zwei Zeilen:

- Die große Zahl ist der **Durchschnitt (⌀)** der Tagesbilanz deiner abgeschlossenen Tage dieser Woche, zum Beispiel „⌀ −320“. Ein Minus ist ein Defizit.
- Die kleine Zeile nennt die **Kalenderwoche** und wie viele Tage zählen, zum Beispiel „KW 49 · 3 von 5 Tagen“.
- Für den Durchschnitt braucht die App **mindestens 3 abgeschlossene Tage**. Vorher steht dort „zu wenig Daten“.

Tippst du auf den Fächer, öffnet sich die Wochenauswertung (siehe 4.7).

**Rechts: „Heute“ (die Tagesringe)**

Zwei Ringe zeigen deinen Tag. Sie starten oben (12 Uhr) und laufen im Uhrzeigersinn. Beide Ringe haben dieselbe Skala. Die Skala richtet sich nach dem größeren Wert von Verbrauch und Zufuhr.

| Ring | Farbe | Bedeutung |
|---|---|---|
| Außen, erster Teil | Dunkelblau | Verbrauch ohne Sport (Grundumsatz × Basisfaktor) |
| Außen, zweiter Teil | Hellblau | Verbrauch durch Aktivitäten |
| Innen | Orange | Zufuhr (was du bisher gegessen und getrunken hast) |

In der Mitte steht fett die **Bilanz von heute** mit Vorzeichen, darunter „von …“ mit deinem Verbrauch. Die Farbe der Zahl:

- Grün: Defizit.
- Rot: Überschuss.
- Normal: ±0.
- Grau: Defizit über 500 kcal.

Ist der orange Ring kürzer als der blaue, hast du noch „Luft“. Ist er länger, hast du mehr gegessen als verbraucht.

Ein Tipp auf die Ringe öffnet den **Tagescheck** von heute. Hast du heute noch nichts erfasst, steht unter der Karte „Noch nichts erfasst“.

> Heute ist immer noch „offen“. Die Bilanz von heute ändert sich also, während du isst. Erst ab 03:00 Uhr am nächsten Tag zählt der Tag in der Auswertung.

### 4.5 Karte „Streak“ (Dranbleiben)

Die Karte zeigt, wie viele Tage du **am Stück** etwas eingetragen hast. Es geht nur ums Eintragen, nicht um gutes oder schlechtes Essen.

**Was zählt:**

- Ein Tag gilt als „eingetragen“, sobald er mindestens einen Eintrag hat. Auch ein ungültiger Tag (zu wenig gegessen) unterbricht die Serie nicht.
- **Heute zählt noch nicht.** Die Serie reicht bis gestern.
- War gestern ein Tag ohne Einträge, aber vorgestern war einer da, **wartet** die Serie. Trägst du gestern nach, läuft sie weiter. Sonst beginnt sie von vorn.

**Was du siehst:**

1. **Flamme und Zahl**: deine aktuelle Serie in Tagen.
2. **Chip „Woche gepflegt“**: erscheint, wenn du in dieser Woche bis gestern an mindestens 5 Tagen etwas eingetragen hast. Hast du erst weniger Tage hinter dir (zum Beispiel in der Startwoche), genügt es, alle diese Tage einzutragen.
3. **Fortschrittsbalken mit Flagge**: Links steht die zuletzt erreichte Marke, rechts mit der Flagge das nächste Ziel.
   - Die Marken sind **3, 7, 14, 30, 50 und 100 Tage**.
   - Danach folgt jeder volle Hunderter: 200, 300 und so weiter.
4. **Punktkette Mo bis So** der laufenden Woche:
   - **Gefüllter Punkt**: Tag mit Einträgen. Die Farbe zeigt die Bilanz wie im Wochenfächer (grün, rot, grau, normal).
   - **Gestrichelter Kreis**: vergangener Tag ohne Einträge. Ein Tipp öffnet den Tagescheck zum Nachtragen.
   - **Kreis mit Rand**: heute.
   - **Blasser Kreis**: kommende Tage.
   - Tage vor deinem Starttag sind gestrichelt und nicht antippbar.
5. **Eine Textzeile**: ein kurzer Satz zu gestern. Die Sätze wechseln je nach Lage:

| Gestern | Aussage der Zeile |
|---|---|
| Tagesziel erreicht | Lob für das Ziel |
| Leichtes Minus | Ermutigung |
| Genau ±0 | Hinweis auf die Punktlandung |
| Kleines Plus (bis 200 kcal) | „Halb so wild“ |
| Größeres Plus (über 200 kcal) | Hinweis, heute wieder auf Kurs zu gehen |
| Sehr großes Defizit (mehr als 500 kcal) | Hinweis, ausreichend zu essen |
| Ungültiger Tag (zu wenig gegessen) | Hinweis, dass der Tag nicht zählt |
| Gestern fehlt noch | Aufforderung zum Nachtragen |
| Noch keine Serie | Aufforderung zum Start |

Die Karte erscheint erst, wenn dein Starttag mindestens einen Tag zurückliegt. Die App belohnt keine extremen Defizite.

### 4.6 Karte mit den Schnellzugriffen

Die Karte hat drei gleich große Knöpfe:

- **„Mahlzeit“**: öffnet den Tab „Mahlzeiten“ für heute.
- **„Aktivität“**: öffnet den Tab „Aktivitäten“ für heute.
- **„Getränk“**: öffnet den Tab „Mahlzeiten“ direkt im Reiter „Getränke“.

Unter einer Trennlinie steht **„Tagescheck“**. Er öffnet den Tagescheck von heute.

### 4.7 Wochenauswertung („Wochen“)

Du erreichst sie mit einem Tipp auf den Wochenfächer. Oben steht „Zurück“.

**Karte „Seit Start“:**

- „Soll“: das, was du nach deinem Zieldefizit in den abgeschlossenen Tagen erreicht hättest.
- „Ist“: das, was du tatsächlich erreicht hast.
- „Differenz zum Plan“: Ist minus Soll. Dahinter steht, ob du „weniger Defizit als geplant“ oder „mehr Defizit als geplant“ hattest.
- Ohne abgeschlossene Tage steht dort „Noch keine abgeschlossenen Tage“.

**Eine Wochenkarte pro Woche** (die neueste oben):

- Titel mit Kalenderwoche und Zeitraum, zum Beispiel „KW 49 · Mo 02.12. – So 08.12.“.
- Eine Zeile mit dem Durchschnitt pro Tag, der Summe und den Tagen: „⌀ −80 kcal/Tag · Summe −240 kcal · 3 von 3 Tagen“. Bei weniger als 3 abgeschlossenen Tagen steht „zu wenig Daten“.
- Die **Tagesleiste** Mo bis So mit der Bilanz jedes Tages:

| Anzeige | Bedeutung |
|---|---|
| Grüne Zahl, zum Beispiel −320 | Defizit |
| Rote Zahl, zum Beispiel +150 | Überschuss |
| ±0 | Genau ausgeglichen |
| Graue Zahl | Sehr großes Defizit (mehr als 500 kcal) |
| Graue Zahl mit „!“, zum Beispiel −1.200! | Ungültiger Tag, zählt nicht |
| Ein Punkt „·“ | Vergangener Tag ohne Einträge |
| Leer | Heute, Zukunft oder vor dem Start |

  Ein Tipp auf einen vergangenen Tag öffnet den Tagescheck.

- **Chips** (nur wenn sie zutreffen):
  - **„Woche gepflegt“**: Du hast an genug Tagen etwas eingetragen.
  - **„Leicht im Minus“**: Der Wochendurchschnitt liegt zwischen −500 und 0 kcal (mit genug Daten).
  - **„3× Tagesziel“**: So oft hast du in der Woche dein Tagesziel erreicht.

**Tagesziel erreicht** heißt: Der Tag ist abgeschlossen, und die Bilanz liegt zwischen −500 kcal und 80 % deines Zieldefizits (zum Beispiel zwischen −500 und −240 bei einem Zieldefizit von 300).

---

## 5. Mahlzeiten erfassen

Öffne den Tab **„Mahlzeiten“**. Oben stehen:

- die Datumszeile (siehe Abschnitt 9) mit dem Knopf **„Tagescheck“**,
- vier Reiter: **„Manuell“**, **„Liste“**, **„Foto“**, **„Getränke“**.

Alles, was du einträgst, landet auf dem Tag, der oben in der Datumszeile steht.

### 5.1 Reiter „Manuell“

Du gibst Name und Kalorien selbst ein.

1. Tippe in das Feld **„Name“** und schreibe, was du gegessen hast.
2. Gib im Feld **„kcal“** die Kalorien ein. Nur ganze Zahlen von 1 bis 5000 sind erlaubt. Der Name darf höchstens 60 Zeichen haben.
3. Tippe auf **„Hinzufügen“** (oder auf „Fertig“ auf der Tastatur).

Der Eintrag erscheint darunter in der Liste. Über der Liste steht die **„Tagessumme“**.

**Einträge in der Liste:**

- Vor jedem Namen steht ein kleines **Herkunftssymbol** (siehe 5.7).
- Ein Tipp auf einen Eintrag öffnet **„Eintrag bearbeiten“**: Name und kcal ändern und „Speichern“, oder „Löschen“.
  - Nach dem Löschen erscheint kurz „Eintrag gelöscht“ mit **„Rückgängig“**.
  - **„Zur Gerichteliste“** (nur bei manuellen Einträgen, Foto- und Barcode-Einträgen) übernimmt den Eintrag in deine Gerichteliste.
- Das **„+“** rechts am Eintrag öffnet **„Noch einmal“**. Du kannst den Eintrag hier kurz anpassen und mit „Hinzufügen“ **nochmals eintragen**, zum Beispiel für einen Nachschlag. Das Original bleibt unverändert. Bei Einträgen mit Zutaten öffnet das „+“ die Zutatenansicht. Dort speicherst du eine Kopie.
- Einträge mit Zutaten (aus einem Foto oder „Mit Zutaten erfassen“) öffnen beim Antippen die Zutatenansicht (siehe 5.5).
- Getränke stehen mit einem Glas-Symbol in der Liste und zählen in die Tagessumme. Sie haben kein „+“. Ein Tipp auf einen Getränke-Eintrag öffnet wie bei Mahlzeiten den Dialog zum Ändern von Name und kcal oder zum Löschen. Mengen änderst du am einfachsten im Reiter „Getränke“.

### 5.2 Reiter „Liste“ (Gerichteliste und Favoriten)

Die Gerichteliste ist dein persönliches Rezeptbuch mit festen Kalorien. Ein Tipp auf ein Gericht trägt es sofort für den gewählten Tag ein. Unten erscheint „Hinzugefügt“ mit **„Rückgängig“**.

- **„Neues Gericht“**: legt ein Gericht mit Name und kcal an. Im Dialog gibt es außerdem **„Mit Zutaten“**, um das Gericht aus Zutaten aufzubauen (siehe 5.5).
- **Favoriten**: Die Liste zeigt nur Gerichte, bei denen du den **Stern** gesetzt hast. Ein Tipp auf den Stern schaltet den Favoriten ein oder aus.
- **„Gericht hinzufügen“**: öffnet eine Auswahl mit **allen anderen Gerichten** (alphabetisch). Oben gibt es ein Suchfeld „Gericht suchen“. Ein Tipp auf ein Gericht trägt es für den Tag ein. Auch hier kannst du den Stern setzen, damit das Gericht in die Favoritenliste wandert.
- **Stift-Symbol**: bearbeitet das Gericht (Name, kcal, „Löschen“). Bei einem Gericht mit Zutaten öffnet der Stift die Seite **„Gericht“** mit den Zutaten.
- Beim Löschen eines Gerichts („Gericht löschen?“) bleiben alle bereits erfassten Einträge erhalten.
- Ein Gerichtename darf nur einmal vorkommen („Dieses Gericht existiert bereits“).
- Sind noch keine Favoriten da, steht: „Noch keine Favoriten. Tippe bei einem Gericht auf den Stern oder wähle es über „Gericht hinzufügen“.“
- Gerichte mit Zutaten tragen den Zusatz „mit Zutaten“.

### 5.3 Reiter „Foto“ (KI-Schätzung und Barcode)

Hier gibt es drei Knöpfe: **„Foto aufnehmen“**, **„Aus Galerie“** und **„Barcode scannen“**.

**Foto mit KI-Schätzung:**

1. Tippe auf „Foto aufnehmen“ oder „Aus Galerie“ und wähle ein Bild deiner Mahlzeit.
2. Du siehst eine Vorschau. Darunter steht, an wen das Foto geschickt wird: „Das Foto wird zur Schätzung an … übertragen.“ Bei Gemini Nano steht dieser Hinweis nicht, denn dort bleibt das Foto auf dem Gerät.
3. Tippe auf **„Kalorien schätzen“**. Du siehst „Kalorien werden geschätzt …“. Mit „Abbrechen“ stoppst du. Mit „Anderes Foto“ wählst du ein neues Bild.
4. Die KI macht einen **Vorschlag**: Name der Mahlzeit, Gesamtgewicht, Kalorien und die einzelnen Zutaten mit Gramm.
5. Prüfe den Vorschlag und passe ihn an (siehe unten).
6. Tippe auf **„Speichern“**.

Der Vorschlag im Detail:

- **„Name der Mahlzeit“** und **„Kalorien“** kannst du direkt ändern. Tippst du die Kalorien von Hand ein, gelten sie so. Änderst du danach Portion oder Zutaten, rechnet die App wieder aus den Zutaten.
- Jede Zutat hat ein kleines **Herkunftsschild**:
  - **„BLS“**: Der Wert stammt aus dem Bundeslebensmittelschlüssel, einer Nährwertdatenbank, die in der App steckt.
  - **„KI-Schätzung“**: Die KI hat den Wert geschätzt.
  - **„eigener Wert“**: Du hast den Wert selbst eingegeben.
- **„Portion“**: Wähle **„klein“**, **„mittel“** oder **„groß“**. Die App zeigt für jede Stufe Gramm und kcal. „Mittel“ ist immer 100 %. „Klein“ und „groß“ sind zu Beginn 75 % und 125 %. Du kannst die Werte in den Einstellungen ändern (siehe 10.5). Änderst du das Gesamtgewicht von Hand, steht dort „angepasst“.
- **„Bearbeiten“** öffnet den Zutaten-Editor (siehe 5.5).
- **„Zur Gerichteliste“** legt die Mahlzeit zusätzlich als Gericht an. Meldungen: „Zur Gerichteliste hinzugefügt“ oder „Gibt es schon in der Gerichteliste“.
- Gibt die KI nur eine Gesamtzahl ohne Zutaten zurück, steht dort „Bearbeiten ist nur mit Zutaten möglich.“ Du kannst dann nur die Kalorien und die Portion ändern.

**Wenn die Schätzung fehlschlägt**, zeigt die App eine Meldung und diese Knöpfe: „Erneut versuchen“ und „Manuell eintragen“.

| Meldung | Was du tun kannst |
|---|---|
| Für die Schätzung fehlt der API-Key. | Mit **„Zu Einstellungen → KI“** den Key eintragen (Abschnitt 10.4). |
| Keine Verbindung zum Anbieter. | Netz prüfen, dann „Erneut versuchen“. |
| Das kostenlose Modell ist gerade ausgelastet. | Später nochmal versuchen. |
| Die Antwort der KI war nicht brauchbar. | „Erneut versuchen“. |
| Das gewählte Modell ist nicht erreichbar. | Mit „Zu Einstellungen → KI“ ein anderes Modell wählen. |
| Foto nicht lesbar. | Ein anderes Foto wählen. |

**Barcode scannen:**

1. Tippe auf „Barcode scannen“. Oben steht der Hinweis: „Die Barcode-Nummer wird an Open Food Facts gesendet.“
2. Tippe auf **„Scannen“** und halte den Barcode der Verpackung vor die Kamera.
3. Die App sucht das Produkt („Produkt wird gesucht …“) und zeigt eine Karte mit **„Name“**, **„kcal pro 100 g“** und **„Menge in g“** (vorbelegt mit 100).
4. Gib die Menge ein, die du gegessen hast. Darunter steht die berechnete Kalorienzahl.
5. Tippe auf **„Speichern“**.

Du kannst Name und kcal pro 100 g ändern, falls Open Food Facts etwas Falsches liefert. Weitere Knöpfe: „Zur Gerichteliste“, „Neu scannen“, „Abbrechen“. Fehlt der Wert „kcal pro 100 g“ im Produkt, musst du ihn selbst eintragen (0 bis 900).

Mögliche Fehler: „Produkt nicht gefunden“, keine Verbindung zu Open Food Facts, Open Food Facts nicht erreichbar oder der Scanner ist auf dem Gerät nicht verfügbar. Dann helfen „Erneut scannen“ oder „Manuell eintragen“.

### 5.4 Reiter „Getränke“

Siehe Abschnitt 6.

### 5.5 Zutaten-Editor und Sperren

Mit Zutaten erfasst du eine Mahlzeit aus einzelnen Lebensmitteln. Du erreichst den Editor auf drei Wegen:

- Im Foto-Vorschlag über **„Bearbeiten“**.
- Im Reiter „Manuell“ über **„Mit Zutaten erfassen“**. Ein schon eingetippter Name wird übernommen. Die Seite startet leer („Noch keine Zutaten – über „Bearbeiten“ hinzufügen“). Mit „Speichern“ legst du den Eintrag an.
- In der Gerichteliste über „Mit Zutaten“ bzw. den Stift bei einem Gericht mit Zutaten.

**So funktioniert der Editor „Zutaten bearbeiten“:**

Oben stehen das **Gesamtgewicht (g)** und die Gesamt-kcal. Darunter folgt eine Zeile pro Zutat mit Name, Herkunftsschild, Gramm, kcal und kcal/100 g.

Das Zusammenspiel der Gewichte regeln **Schlösser**:

- **Schloss bei einer Zutat**:
  - Wenn du die Gramm einer Zutat änderst, wird sie automatisch **gesperrt**. Die anderen, freien Zutaten passen sich so an, dass das **Gesamtgewicht gleich bleibt**.
  - Eine gesperrte Zutat ändert sich nicht, wenn du andere Zutaten änderst.
  - Mit einem Tipp auf das Schloss sperrst oder gibst du die Zutat wieder frei.
  - Sind **alle** Zutaten gesperrt, steht „Tippe auf ein Schloss, um eine Zutat freizugeben“. Dann lässt sich auch das Gesamtgewicht nicht ändern.
- **Schloss am Gesamtgewicht**:
  - **Fest** („Gesamtgewicht fest: Änderungen an Zutat verteilen sich auf Mengen der freien Zutaten“): Das Gesamtgewicht bleibt, die anderen Zutaten gleichen aus.
  - **Frei** („Gesamtgewicht frei: Änderung an Zutat ändert das Gesamtgewicht“): Ändert sich eine Zutat, ändert sich nur das Gesamtgewicht.
  - Ein Tipp auf das Schloss neben dem Gesamtgewicht schaltet um.
- Wenn du eine Zutat größer machst, als es bei festem Gesamtgewicht möglich ist, steht rot „Höchstens … g, solange das Gesamtgewicht … g ist“.

**Weitere Funktionen:**

- **Name oder Herkunftsschild antippen**: öffnet **„Lebensmittel wählen“**. Du suchst im Bundeslebensmittelschlüssel („Suche im BLS“) und tippst ein Lebensmittel an. Die Gramm bleiben, die kcal ändern sich. Bei sehr vielen Treffern steht „Weitere Treffer – Suchbegriff verfeinern“.
- **„Eigener Wert kcal/100 g (0 bis 900)“** mit **„Übernehmen“**: setzt einen eigenen Wert, wenn du ihn von der Verpackung kennst.
- **„Zutat hinzufügen“**: Suche ein Lebensmittel, gib die Gramm an (1 bis 2000) und tippe auf „Hinzufügen“. Du siehst die kcal live („= 120 kcal“). Das Gesamtgewicht wächst um diese Menge.
- **Papierkorb** bei einer Zutat: entfernt sie. Das Gesamtgewicht sinkt. Die letzte Zutat lässt sich nicht löschen.
- **„Zurücksetzen“**: stellt die ursprüngliche KI-Schätzung wieder her. Danach erscheint „Zurückgesetzt“ mit **„Rückgängig“**.
- **„Fertig“** bringt dich zurück zum Vorschlag.

### 5.6 Mahlzeit einem früheren Tag zuordnen

Mit den Pfeilen in der Datumszeile oder einem Tipp auf das Datum wählst du den Tag, für den du etwas einträgst (siehe Abschnitt 9). Alle Wege oben gelten dann für diesen Tag.

### 5.7 Herkunftssymbole

Das kleine Symbol vor einem Eintrag oder Gericht zeigt, woher er kommt:

| Symbol | Bedeutung |
|---|---|
| Kamera | Per Foto erfasst |
| Barcode | Per Barcode erfasst |
| Zettel | Manuell erfasst |
| Glas | Getränk |

Bei Gerichten aus der Gerichteliste zeigt das Symbol, wie das Gericht ursprünglich entstanden ist.

---

## 6. Getränke

Getränke findest du im Tab „Mahlzeiten“ im Reiter **„Getränke“**. Der Schnellzugriff „Getränk“ auf dem Dashboard öffnet diesen Reiter direkt. Auch im Tagescheck gibt es einen Getränke-Abschnitt.

Oben steht **„Getränke: …“** mit der Summe der Kalorien des Tages.

### 6.1 Favoriten und Karten

Im Reiter siehst du eine **Karte pro Getränk**. Das sind deine **Favoriten** und alle Getränke, die du heute schon eingetragen oder über „Getränk hinzufügen“ ergänzt hast. Jede Karte zeigt den Namen, die Liter und die kcal des Tages.

### 6.2 Mengen-Buttons

Auf jeder Karte stehen Knöpfe wie **„+ 0,2 l“**, **„+ 0,33 l“**, **„+ 0,5 l“**. Ein Tipp addiert diese Menge zur Tagesmenge. Das passiert sofort.

- Hast du einen Knopf mehrmals getippt, steht dahinter ein Zähler, zum Beispiel „+ 0,5 l ×2“.
- Ein Getränk kann am Tag höchstens 10 Liter erreichen. Darüber passiert nichts.
- **„Rückgängig“** macht den letzten Schritt dieses Getränks rückgängig.
- **„Zurücksetzen“** setzt das Getränk für den Tag auf null.
- Der **Papierkorb** entfernt das Getränk für den Tag samt Zähler. Das ist **nicht** rückgängig zu machen und fragt nicht nach.

### 6.3 Weitere Getränke hinzufügen

Tippe auf **„Getränk hinzufügen“**. Es öffnet sich eine Liste mit allen Getränken, die gerade keine Karte haben. Oben gibt es ein Suchfeld „Getränk suchen“. Jede Zeile zeigt Name und kcal pro Liter. Ein Tipp legt die Karte an. Mit den Mengen-Buttons trägst du dann die Menge ein.

Gibt es keine Getränke, steht: „Es gibt noch keine Getränke. Lege sie unter „Getränke verwalten“ an.“ Sind keine Favoriten da, steht ein Hinweis, wie du welche markierst.

### 6.4 Getränke verwalten

Tippe auf **„Getränke verwalten“**. Du siehst die Liste aller Getränke mit kcal pro Liter und den Mengen. Mit dem **Stern** markierst du Favoriten.

**Neues Getränk anlegen (oder ein Getränk bearbeiten):**

1. Tippe auf **„Neues Getränk“** (oder auf den Stift bei einem Getränk).
2. Optional: Tippe auf **„Aus Katalog suchen“**. Du suchst im Katalog nach einem Getränk. Ein Tipp übernimmt Name und kcal pro Liter.
3. Prüfe das Feld **„Name“**.
4. Trage **„kcal pro Liter“** ein (ganze Zahl von 1 bis 9000).
5. Wähle bei **„Mengen-Buttons (Liter)“** die Mengen, die als Knöpfe erscheinen sollen. Es gibt 0,02, 0,1, 0,2, 0,33, 0,4, 0,5, 0,7, 0,75 und 1 Liter. Mindestens eine Menge ist Pflicht. Neue Getränke starten mit 0,2, 0,33 und 0,5 Litern.
6. Schalte **„Favorit“** ein oder aus.
7. Tippe auf „Speichern“.

Gut zu wissen:

- Eine Änderung der kcal pro Liter gilt **nur für neu gespeicherte** Getränke. Bestehende Einträge behalten ihre kcal.
- Getränke löschen: im Bearbeiten-Dialog auf „Löschen“. Bereits erfasste Einträge bleiben erhalten.
- Ein Getränkename darf nur einmal vorkommen („Dieses Getränk existiert bereits“).

---

## 7. Aktivitäten

Öffne den Tab **„Aktivitäten“**. Oben stehen die Datumszeile mit dem Knopf „Tagescheck“, die Knöpfe **„Aktivität hinzufügen“** und **„Typen verwalten“**, die **„Summe“** der Aktivitäts-kcal des Tages und die Liste.

### 7.1 Aktivität eintragen

1. Tippe auf **„Aktivität hinzufügen“**.
2. Wähle bei **„Typ wählen“** die Aktivität, zum Beispiel „Gehen“, „Joggen“ oder „Radfahren 20 km/h“.
3. Gib bei **„Dauer (Minuten)“** die Zeit ein (1 bis 600). Das Feld ist mit der Dauer deines letzten Eintrags dieses Typs vorbelegt, sonst mit 30.
4. Du siehst live die geschätzten Kalorien („≈ 250 kcal“).
5. Tippe auf **„Hinzufügen“**.

In der Liste steht pro Eintrag der Typ, die Dauer, die Quelle („Manuell“ oder „Health Connect“) und die kcal. Ein Tipp auf einen manuellen Eintrag öffnet ihn zum Ändern der Dauer („Speichern“) oder zum **„Löschen“**. Nach dem Löschen kannst du es mit **„Rückgängig“** zurückholen. Den Typ eines Eintrags kannst du nicht ändern.

### 7.2 Typen und MET-Wert

Jeder Typ hat einen **MET-Wert**. Er sagt, wie anstrengend eine Aktivität ist. Ruhiges Sitzen hat den Wert 1, Joggen etwa 7,5. Die App berechnet daraus mit deinem Profil und der Dauer den Kalorienverbrauch. Berechnet wird nur der Mehrverbrauch gegenüber dem Ruhezustand.

Beim ersten Start gibt es drei Typen: „Gehen“ (MET 3,8), „Joggen“ (MET 7,5) und „Radfahren 20 km/h“ (MET 8,0).

**Typen verwalten:**

1. Tippe auf **„Typen verwalten“**. Die Liste „Aktivitätstypen“ zeigt jeden Typ mit „MET …“.
2. Tippe auf **„Neuer Typ“** oder auf einen vorhandenen Typ.
3. Gib **„Name“** und **„MET“** ein. Der MET-Wert muss zwischen 1 und 23 liegen. Der Name darf höchstens 60 Zeichen haben und nur einmal vorkommen.
4. Tippe auf „Speichern“.

Den MET-Wert für deine Sportart in der passenden Intensität findest du in Tabellen im Internet (Stichwort „Compendium of Physical Activities“). Alle Typen lassen sich ändern und löschen. Ein Typ, den noch Einträge verwenden, kann nicht gelöscht werden: „Dieser Typ wird noch von Einträgen verwendet und kann nicht gelöscht werden.“

Hat ein Typ keinen MET-Wert, sagt der Eintrags-Dialog „Bitte zuerst den MET-Wert festlegen“. Mit **„Typ bearbeiten“** kommst du direkt zum Editor.

### 7.3 Schritte über Health Connect

Die App kann deine Tagesschritte aus **Health Connect** übernehmen. Es werden nur **Schritte** gelesen, und zwar die von **Google Fit**. Die App schreibt nichts nach Health Connect und liest nicht im Hintergrund.

**Einrichten:**

1. Öffne „Mehr“, dann „Einstellungen“ und den Abschnitt „Health Connect“.
2. Tippe auf **„Mit Health Connect verbinden“** und erlaube den Zugriff auf Schritte.
3. Der Status ändert sich auf „Verbunden: Schritte werden übernommen.“
4. Wichtig: Damit Health Connect die Schritte von Google Fit überhaupt zählen kann, müssen Sie in der Health Connect App auch Google Fit als Gesundheits-App mit Health Connect verbinden. 

**Wie die Schritte zählen:**

- Die App übernimmt die Schritte, wenn du sie öffnest, direkt nach dem Verbinden und nach einer Änderung des Schritte-Sockels. Sie liest höchstens die letzten 30 Tage und nie vor deinem Starttag.
- Pro Tag entsteht ein Eintrag **„Gehen (Schritte)“**. Er zeigt zum Beispiel „8.234 Schritte · Health Connect“.
- Nur Schritte **über dem Sockel** zählen (siehe unten). **100 Schritte entsprechen 1 Minute Gehen.**
- Der Eintrag von **heute** wächst im Lauf des Tages mit. Der von **gestern** wird noch einmal aktualisiert, falls später Schritte nachgeliefert werden. Ältere Tage ändern sich nicht mehr.
- Diese Einträge kannst du nicht bearbeiten oder löschen. Stattdessen gibt es den Schalter **„Zählt mit“**. Schaltest du ihn aus, zählt der Tag nicht mehr in deine Bilanz. Der Eintrag bleibt sichtbar, zeigt aber keine kcal.
- Steht bei einem Schritte-Eintrag **„möglicherweise doppelt“**, hast du am selben Tag auch selbst „Gehen“ eingetragen. Schalte dann eines von beiden aus. Legt die App einen Schritte-Eintrag an, während du schon „Gehen“ von Hand eingetragen hast, ist „Zählt mit“ von Anfang an aus.

**Der Schritte-Sockel (Grundwert der Schritte):**

Dein **Basisfaktor** deckt schon einen normalen Tag mit Alltagsbewegung ab. Deshalb zählen nur die Schritte **über** dem **„Schritte-Sockel pro Tag“** als Aktivität. Der Standard sind 3000 Schritte. Du stellst ihn in den Einstellungen mit „−“ und „+“ in 500er-Schritten ein (0 bis 10.000).

- Der Basisfaktor sollte einen Tag mit etwa so vielen Schritten abbilden.
- Trage „Gehen“ deshalb **nicht zusätzlich von Hand** ein, wenn du Health Connect nutzt.
- Eine Änderung des Sockels gilt **ab heute**, nicht für frühere Tage.

Fehlt in „Typen verwalten“ der Typ „Gehen“, steht in den Einstellungen: „Es gibt keinen Aktivitätstyp „Gehen“. Ohne ihn werden keine Schritte übernommen.“

---

## 8. Gewicht

Im Tab **„Gewicht“** siehst du von oben nach unten:

1. **„Trend 79,6 kg“**: dein Trendgewicht. Es ist die wichtigste Zahl, weil es Tagesschwankungen glättet.
2. Die **Veränderung pro Woche**, zum Beispiel „−0,40 kg/Woche“. Sie vergleicht den Trend von heute mit dem von vor 14 Tagen.
3. Das **Diagramm**.
4. Die **Prognose-Karte**.
5. Den Knopf **„Gewicht erfassen“**.
6. Die **Liste der Messungen** (die neueste oben).

### 8.1 Messung eintragen, ändern, löschen

**Eintragen:**

1. Tippe auf **„Gewicht erfassen“**.
2. Wähle das Datum (Knopf „Datum: …“). Möglich ist jeder Tag zwischen deinem Starttag und heute.
3. Gib **„Gewicht (kg)“** ein, zum Beispiel 79,6. Erlaubt sind 30 bis 300 kg.
4. Tippe auf „Speichern“.

**Ändern:** Tippe in der Liste auf den **Stift**. Das Datum bleibt fest, das Gewicht änderst du.

**Löschen:** Tippe auf den **Papierkorb** und bestätige mit „Löschen“. Danach kannst du es mit **„Rückgängig“** zurückholen.

Mehrere Messungen am selben Tag werden vor der Trendberechnung gemittelt. Wiege dich am besten immer unter ähnlichen Bedingungen, zum Beispiel morgens.

### 8.2 Diagramm

Das Diagramm zeigt **Punkte** für deine einzelnen Messungen und eine **Linie** für den Trend. Oben wählst du den Zeitraum: **„1 W“**, **„2 W“**, **„4 W“**, **„3 M“** oder **„Alles“**. Liegt im Zeitraum keine Messung, steht „Keine Messung in diesem Zeitraum“.

### 8.3 Prognose-Karte

Die Karte steht unter dem Diagramm. Sie zeigt, wann du dein **Zielgewicht** erreichen könntest. Jede Aussage ist eine **Schätzung**. Dafür brauchst du ein Zielgewicht (siehe 10.2). Ohne Zielgewicht steht dort „Zielgewicht in den Einstellungen setzen“.

- **„Plan“**: Datum, an dem du dein Zielgewicht erreichst, wenn du jeden Tag dein Zieldefizit schaffst.
- **„Aktueller Verlauf“**: Datum nach dem tatsächlichen Verlauf der letzten 28 Tage. Dazu steht, in welchem Zeitraum es möglich wäre („möglich zwischen … und …“), oder „frühestens am …“.
- „zu wenig Daten, mindestens 7 abgeschlossene Tage“: Für den aktuellen Verlauf brauchst du mindestens 7 abgeschlossene Tage.
- „Zielgewicht bei aktuellem Verlauf nicht erreichbar“: Dein Verlauf geht in die falsche Richtung.
- „Zielgewicht laut Trend erreicht“: Du bist am Ziel.

---

## 9. Der Tagescheck

Der Tagescheck zeigt auf einen Blick, was an einem Tag passiert ist. Du erreichst ihn:

- über **„Tagescheck“** auf dem Dashboard (heute),
- über die Ringe von heute,
- über den Knopf **„Tagescheck“** in den Tabs „Mahlzeiten“ und „Aktivitäten“,
- über den Hinweis „Vortage ohne Einträge“, über Punkte der Streak-Karte und Tage in den Wochenkarten,
- über die Abend-Benachrichtigung (Knopf „Ergänzen“ oder ein Tipp auf die Nachricht).

### 9.1 Was er zeigt

- **Datumszeile** mit Pfeilen („Voriger Tag“, „Nächster Tag“). Ein Tipp auf das Datum öffnet einen Kalender (mit „OK“ und „Abbrechen“). Du kommst bis zu deinem Starttag zurück und bis heute vor. Für heute steht „Heute, …“.
- **Bilanz-Ring** mit der Bilanz in der Mitte sowie daneben **„Zufuhr“** und **„Verbrauch“**.
- **„Mahlzeiten“** mit Summe und allen Einträgen. Getränke stehen nicht hier, sondern weiter unten. Unter der Liste steht **„Mahlzeit ergänzen“**.
- **„Aktivitäten“** mit Summe und allen Einträgen mit Minuten. Darunter steht **„Aktivität ergänzen“**.
- **„Getränke“** mit den Karten wie in Abschnitt 6 und dem Knopf **„Getränk ergänzen“**.
- Ganz unten eine **Statuszeile**.

Fehlt etwas in einem Abschnitt, steht dort „Keine Einträge“. Ein Tipp auf einen Eintrag öffnet „Mahlzeiten“ bzw. „Aktivitäten“ für diesen Tag.

### 9.2 Status eines Tages

Die App legt den Status selbst fest. Einen „Abschließen“-Knopf gibt es nicht. Ein Tag läuft von **03:00 Uhr bis 03:00 Uhr**. Einträge zwischen 00:00 und 02:59 Uhr gehören zum Vortag.

| Statuszeile | Bedeutung |
|---|---|
| „Heute – zählt ab 03:00“ | Der Tag läuft noch. Er zählt ab 03:00 Uhr am nächsten Tag. |
| „Zählt in der Auswertung“ | Der Tag ist **abgeschlossen**: vergangen und mit Einträgen. Er fließt in Wochenschnitt, Summe und Prognose ein. |
| „Ohne Einträge – zählt nicht“ | Vergangener Tag ohne Einträge. Er fehlt in der Auswertung. |
| „Ungültig (zählt nicht)“ | Vergangener Tag, an dem du **zu wenig gegessen** hast. |

**Wann ist ein Tag ungültig?** Wenn deine Zufuhr unter der **Mindestzufuhr** liegt. Die Mindestzufuhr ist dein Grundumsatz minus 200 kcal. Sie ist fest und lässt sich nicht ändern. Genau auf dem Wert gilt der Tag noch. Die App zeigt dazu den Hinweis: „Die Zufuhr (…) liegt unter der Mindestzufuhr von …. Der Tag zählt nicht in Auswertung und Prognose. Du kannst jederzeit etwas ergänzen.“

Die Idee dahinter: Sehr niedrige Zahlen sind meist vergessene Einträge, und die App will keine Radikaldiäten fördern.

### 9.3 Nachtragen

Jeder vergangene Tag ab deinem Starttag lässt sich nachbearbeiten.

1. Öffne den Tagescheck des Tages (zum Beispiel über „Vortage ohne Einträge“).
2. Tippe auf „Mahlzeit ergänzen“, „Aktivität ergänzen“ oder „Getränk ergänzen“.
3. Trage nach, was fehlt.

Der Status des Tages und die Bilanz werden sofort neu berechnet. Ein Tag ohne Einträge wird mit dem ersten Eintrag „abgeschlossen“ oder „ungültig“.

---

## 10. Einstellungen

Öffne „Mehr“ und dann „Einstellungen“. Die Seite hat von oben nach unten diese Teile: Basisfaktor, „Abend-Erinnerung“, „KI“, „Portionsgrößen“, „Health Connect“, „Daten“ und „Quellen“. Die „Zielmarke“ ist ein eigener Punkt in „Mehr“.

Änderungen an Basisfaktor und Zieldefizit gelten **ab heute**. Frühere Tage behalten ihre damaligen Werte.

### 10.1 Überblick

| Einstellung | Was sie bewirkt | Wo |
|---|---|---|
| Basisfaktor | Wie viel Alltagsverbrauch zum Grundumsatz dazukommt | Einstellungen |
| Zieldefizit | Dein Tagesziel für das Minus | „Mehr“ → „Zielmarke“ |
| Zielgewicht | Ziel für die Prognose | „Mehr“ → „Zielmarke“ |
| Abend-Erinnerung | Tägliche Benachrichtigung | Einstellungen |
| KI | Foto-Schätzung: Keys, Modelle | Einstellungen |
| Portionsgrößen | Prozentwerte für „klein“ und „groß“ | Einstellungen |
| Health Connect | Schritte übernehmen, Sockel | Einstellungen |
| Daten | Export, Import, Sicherung | Einstellungen |
| Quellen | Herkunft der Daten | Einstellungen |

### 10.2 Zielmarke: Zieldefizit und Zielgewicht

Öffne „Mehr“ und dann „Zielmarke“.

**Zieldefizit:**

- Der **Regler** stellt dein Zieldefizit pro Tag ein, in 25er-Schritten, mindestens 100 kcal. Oben steht zum Beispiel „Zieldefizit: 300 kcal pro Tag“.
- Gespeichert wird, wenn du den Regler loslässt.
- Der Regler geht höchstens bis 500 kcal. Das Maximum ist kleiner, wenn dein Verbrauch zu wenig Spielraum über der Mindestzufuhr lässt. Es richtet sich nach deinem durchschnittlichen Verbrauch der letzten 14 Tage.
- Darunter steht „Erwarteter Verlust in 6 Monaten: ca. … kg (Schätzung)“.
- Ist kein Defizit von mindestens 100 kcal möglich, ist der Regler **gesperrt** und die App erklärt, warum.

**Zielgewicht (optional):**

1. Gib bei **„Zielgewicht in kg (optional)“** dein Ziel ein.
2. Tippe auf **„Übernehmen“**.

Es gibt eine Untergrenze, die zu deiner Größe passt (BMI 18,5). Sie steht neben dem Feld („mindestens … kg“). Ein zu niedriger Wert wird abgelehnt. Ein leeres Feld löscht das Zielgewicht.

### 10.3 Basisfaktor

Der **Basisfaktor** legt fest, wie viel mehr als dein Grundumsatz du im Alltag ohne Sport verbrauchst.

- Mit **„−“** und **„+“** änderst du ihn in Schritten von 0,05. Die Zahl dazwischen zeigt den aktuellen Wert, zum Beispiel 1,20.
- Der erlaubte Bereich ist 1,00 bis 1,60. Der Standard ist 1,20.
- Ein höherer Wert heißt: Du bist im Alltag aktiver. Dein Verbrauch steigt.
- Wenn du Schritte über Health Connect übernimmst, sollte der Faktor einen Tag mit etwa so vielen Schritten abbilden wie dein Schritte-Sockel.
- Ein neuer Wert gilt ab heute.

### 10.4 KI (Foto-Schätzung)

Die KI schätzt aus einem Foto, was auf deinem Teller liegt. Du hast drei Möglichkeiten:

| Anbieter | Braucht einen Key? | Foto verlässt das Gerät? |
|---|---|---|
| **OpenRouter** | Ja („OpenRouter-Key“) | Ja, geht an OpenRouter |
| **Google Gemini** | Ja („Gemini-Key“) | Ja, geht an Google |
| **Gemini Nano (auf dem Gerät)** | Nein | Nein, die Schätzung läuft auf dem Handy |

Standardmäßig ist ein kostenloses OpenRouter-Modell aktiv. Es bleibt aber unbenutzbar, bis du einen Key eingetragen hast.

**Einen eigenen API-Key eintragen:**

1. Lege beim Anbieter (OpenRouter oder Google AI Studio) einen API-Key an.
2. Öffne in den Einstellungen den Abschnitt „KI“. Dort gibt es einen Block „OpenRouter-Key“ und einen Block „Gemini-Key“.
3. Füge den Key in das Feld **„API-Key“** ein. Mit **„Zeigen“** und **„Verbergen“** blendest du die Eingabe ein oder aus.
4. Tippe auf **„Speichern“**. Das Feld wird danach geleert.
5. Unter dem Block steht „Key hinterlegt“ oder „Kein Key hinterlegt“.

Ein gespeicherter Key wird nie wieder angezeigt. Er liegt verschlüsselt auf deinem Gerät und kommt in keinen Export. Mit **„Key löschen“** entfernst du ihn.

**Modell wählen:**

- Unter **„Modelle“** steht eine Liste. Tippe auf ein Modell, um es zu **aktivieren**. Das aktive Modell wird für die Foto-Schätzung genutzt.
- Zu Beginn stehen je ein kostenloses Modell von OpenRouter und von Gemini in der Liste. Als letzte Zeile steht **„Gemini Nano (auf dem Gerät)“**. Dazu stehen Statuszeilen: „Auf diesem Gerät nicht verfügbar“, „Wird bei Auswahl geladen“, „Wird geladen …“ oder „Bereit“. Nano kannst du nur wählen, wenn dein Gerät es kann.
- **„Modell hinzufügen“**: Wähle den Anbieter, trage die **„Modell-ID“** ein und tippe auf „OK“. Die ID kopierst du von openrouter.ai/models bzw. aus Google AI Studio, zum Beispiel qwen/…:free.
- **„Modell löschen“**: entfernt ein Modell. Das letzte Modell der Liste bleibt immer erhalten. Nano lässt sich nicht löschen.

Unter der Liste steht ein Hinweis: Kostenlose Modelle sind begrenzt und können deine Fotos zur Verbesserung ihrer Dienste nutzen.

### 10.5 Portionsgrößen

Hier stellst du ein, was „klein“ und „groß“ im Portionsregler der Foto-Schätzung bedeuten. „Mittel“ ist immer 100 %.

| Einstellung | Bereich | Standard |
|---|---|---|
| Klein | 50 bis 95 % | 75 % |
| Groß | 105 bis 200 % | 125 % |

Du änderst die Werte mit „−“ und „+“ in 5-Prozent-Schritten.

### 10.6 Abend-Erinnerung

Die App kann dich abends erinnern, deinen Tag zu prüfen.

| Option | Bedeutung |
|---|---|
| Schalter **„Täglich erinnern, den Tag abzuschließen“** | Schaltet die Erinnerung an oder aus. Sie ist zu Beginn an. |
| **„Uhrzeit …“** | Tippe darauf und wähle die Zeit. Erlaubt sind 12:00 bis 23:59 Uhr. Standard ist 22:00 Uhr. |

Die Nachricht lautet: „Hast du heute alles eingetragen?“ Sie erscheint immer, wenn die Erinnerung an ist, auch wenn du schon alles eingetragen hast. Der Knopf **„Ergänzen“** und ein Tipp auf die Nachricht öffnen den Tagescheck von heute.

**Berechtigung:** Ab Android 13 fragt die App nach dem Start einmal nach der Erlaubnis für Benachrichtigungen. Der Dialog heißt „Abend-Erinnerung“ und hat die Knöpfe „Weiter“ und „Nicht jetzt“. Sagst du nein, erscheint auf dem Dashboard der Hinweis aus 4.3.

### 10.7 Health Connect

Siehe auch Abschnitt 7.3. Hier siehst du:

- den **Status**: „Verbunden: Schritte werden übernommen.“, „Nicht verbunden.“, „Health Connect ist nicht installiert – im Play Store installieren.“ oder „Health Connect ist auf diesem Gerät nicht verfügbar.“,
- den Knopf **„Mit Health Connect verbinden“** (solange du nicht verbunden bist),
- „Schritte-Sockel pro Tag“ mit „−“ und „+“ (500er-Schritte),
- Erklärtexte und den Datenschutzhinweis: Die App liest nur Schritte von Google Fit, und die Daten bleiben auf dem Gerät.

Hast du die Berechtigung verweigert, steht: „Ohne Berechtigung kann die App keine Schritte lesen. Du kannst sie jederzeit erneut erteilen.“

### 10.8 Daten: Export, Import, Sicherung

Im Abschnitt **„Daten“** gibt es drei Knöpfe.

**„Daten exportieren (JSON)“** erstellt eine **Sicherung** all deiner Daten.

1. Tippe auf den Knopf.
2. Wähle einen Speicherort und einen Dateinamen (vorgeschlagen: kilocoach-backup-Datum.json).
3. Die App meldet „Die Datei wurde gespeichert.“

Die Sicherung enthält Profil, Mahlzeiten und Getränke, Gerichte, Getränke- und Aktivitätstypen, Aktivitäten, Gewichte, Tagesabschlüsse und Einstellungen. Deine API-Keys sind **nicht** dabei.

**„Tabellen exportieren (CSV)“** erstellt eine ZIP-Datei (vorgeschlagen: kilocoach-export-Datum.zip) mit Tabellen für Tage, Mahlzeiten, Aktivitäten und Gewichte. Du kannst sie in einem Tabellenprogramm öffnen. Sie ist für Auswertungen gedacht, nicht zum Wiederherstellen.

**„Daten importieren“** liest eine JSON-Sicherung wieder ein.

1. Tippe auf den Knopf und wähle die Datei.
2. Es erscheint die **„Import-Vorschau“** mit Dateiversion, Zeitraum und der Anzahl der Einträge je Art. Eventuelle Hinweise stehen dabei.
3. Wähle den Modus:
   - **„Zusammenführen“**: Vorhandene Daten bleiben, neuere Einträge aus der Datei gewinnen.
   - **„Ersetzen“**: **Alle** vorhandenen Daten werden gelöscht und durch die Datei ersetzt. Vorher legt die App automatisch ein **Sicherheits-Backup** in der App an.
4. Tippe auf **„Importieren“**.
5. Du siehst „Import abgeschlossen“ mit der Anzahl hinzugefügter, aktualisierter und unveränderter Einträge.

Erst „Importieren“ ändert etwas. Ist die Datei fehlerhaft (zum Beispiel keine Kilocoach-Sicherung, zu neue Version oder ungültige Werte), steht „Datei nicht importierbar“ und es wird **nichts verändert**.

### 10.9 Quellen

Der Abschnitt **„Quellen“** nennt die Herkunft der Daten:

- Nährwerte: Bundeslebensmittelschlüssel (BLS) 4.0 des Max Rubner-Instituts (Lizenz CC BY 4.0). Die App übernimmt nur die Energiewerte. Ein Link führt zur Quelle.
- Produktdaten beim Barcode-Scan: Open Food Facts (Lizenz ODbL).

---

## 11. Häufige Fragen und Tipps

**Mein Tag steht auf „Ungültig“. Was nun?**
Du hast weniger als die Mindestzufuhr (Grundumsatz minus 200 kcal) eingetragen. Prüfe, ob etwas fehlt, und trage es nach. Sobald die Zufuhr reicht, zählt der Tag.

**Warum zeigt der Fächer „zu wenig Daten“?**
Die Wochenauswertung braucht mindestens 3 abgeschlossene Tage in der Woche. Heute zählt noch nicht.

**Warum zählt heute noch nicht?**
Ein Tag wird erst um 03:00 Uhr am nächsten Tag abgeschlossen. So kannst du abends noch in Ruhe nachtragen.

**Ich habe nach Mitternacht noch gegessen. Auf welchen Tag kommt das?**
Alles bis 02:59 Uhr gehört zum Vortag.

**Ich war zwei Tage nicht in der App.**
Kein Problem. Der Hinweis „Vortage ohne Einträge“ führt dich zum Nachtragen. Die Streak-Serie wartet einen Tag.

**Ich habe etwas doppelt eingetragen.**
Tippe den Eintrag an und wähle „Löschen“. Danach hilft „Rückgängig“ bei Fehlern.

**Wo ändere ich mein Gewicht?**
Im Tab „Gewicht“ mit „Gewicht erfassen“. Das Profil enthält nur Größe, Geburtsjahr und Geschlecht zum Bearbeiten.

**Warum ändert sich mein Grundumsatz?**
Er wird mit deinem **Trendgewicht** berechnet und folgt deshalb deinem Gewichtsverlauf.

**Die Foto-Schätzung funktioniert nicht.**
Meist fehlt der API-Key. Trage ihn in „Einstellungen“ → „KI“ ein. Ist das kostenlose Modell ausgelastet, probiere es später oder wähle ein anderes Modell. Sonst bleibt „Manuell eintragen“.

**Meine Schritte stehen doppelt in der Liste.**
Du hast „Gehen“ von Hand eingetragen und gleichzeitig Health Connect aktiv. Schalte bei einem der beiden Einträge „Zählt mit“ aus bzw. lösche den manuellen Eintrag.

**Tipps für den Alltag**

- Trage direkt nach dem Essen ein. Dafür sind Favoriten und die Gerichteliste da.
- Nutze „+“ am Eintrag („Noch einmal“) für Dinge, die du öfter isst.
- Wiege dich etwa dreimal pro Woche zur gleichen Tageszeit. Der Trend sagt mehr als einzelne Werte.
- Schau auf den Wochendurchschnitt, nicht auf einzelne Tage. Ein roter Tag ist kein Drama.
- Mache regelmäßig eine Sicherung („Daten exportieren (JSON)“), vor allem vor einem Handywechsel.
- Gehe bei der Foto-Schätzung den Vorschlag kurz durch. Die KI schätzt, sie misst nicht. Mit dem Portionsregler und dem Zutaten-Editor korrigierst du schnell.
