# Kilocoach selbst bauen und auf das Smartphone bringen

Diese Anleitung setzt keine Vorkenntnisse voraus. Sie beschreibt Windows, unter macOS und Linux sind die Schritte gleich. Du brauchst:

- einen PC mit etwa **15 GB freiem Speicher** (Android Studio, SDK, Gradle-Cache),
- ein **Android-Smartphone mit Android 12 oder neuer**,
- ein USB-Kabel, das Daten überträgt (manche Ladekabel können nur laden),
- etwa 30 Minuten, beim ersten Mal vor allem für Downloads.

## 1. Android Studio installieren

1. Lade Android Studio unter <https://developer.android.com/studio> herunter, die aktuelle stabile Version.
2. Installiere es mit den Standardeinstellungen.
3. Beim ersten Start fragt der Setup-Assistent nach dem Installationstyp. Wähle **Standard** und akzeptiere die Lizenzen. Er lädt dann das Android-SDK herunter, das dauert einige Minuten.

## 2. Projekt herunterladen

**Variante A, ohne Git (am einfachsten):**
1. Öffne die Projektseite auf GitHub.
2. Klicke auf den grünen Button **Code** und dann auf **Download ZIP**.
3. Entpacke die ZIP-Datei in einen Ordner **ohne Leerzeichen und Umlaute** im Pfad, z. B. `C:\Projekte\kilocoach`.

**Variante B, mit Git (Updates gehen später mit einem Klick):**
1. Im Startfenster von Android Studio klickst du auf **Clone Repository**. Ist schon ein Projekt offen, findest du es unter **File → New → Project from Version Control**.
2. Unter **URL** trägst du die Adresse aus GitHub ein (Button **Code**, Adresse mit `https://…/kilocoach.git`).
3. Als **Directory** wählst du z. B. `C:\Projekte\kilocoach` und klickst auf **Clone**. Wenn Git fehlt, bietet Android Studio an, es zu installieren. Bestätige das.

## 3. Projekt öffnen und den ersten Build abwarten

1. Bei Variante A wählst du **Open** und dann den entpackten Ordner, also den, in dem `settings.gradle.kts` liegt. Bei Variante B öffnet sich das Projekt von selbst.
2. Wenn Android Studio fragt, ob du dem Projekt vertraust, klickst du auf **Trust Project**.
3. Jetzt läuft der **Gradle Sync**, unten rechts erscheint ein Fortschrittsbalken. Beim ersten Mal lädt er mehrere hundert MB, auch eine passende Java-Version. Das kann 5 bis 15 Minuten dauern.
4. Meldet Android Studio, dass eine **SDK-Plattform fehlt** (z. B. „Android API 37“), klickst du in der Meldung auf **Install** bzw. **Install missing platform and sync project**.
5. Der Sync ist fertig, wenn unten keine Fehler stehen und oben in der Werkzeugleiste **app** ausgewählt ist.

Die Datei `local.properties` legt Android Studio selbst an. Sie enthält nur den Pfad zu deinem SDK und gehört nicht ins Git.

## 4. Smartphone vorbereiten (einmalig)

1. Öffne auf dem Smartphone **Einstellungen → Über das Telefon**.
2. Tippe **7-mal auf „Build-Nummer“**, bis „Du bist jetzt Entwickler“ erscheint. Bei manchen Herstellern steht die Build-Nummer unter „Softwareinformationen“.
3. Öffne **Einstellungen → System → Entwickleroptionen** und schalte **USB-Debugging** ein.
4. Verbinde das Smartphone per USB mit dem PC.
5. Auf dem Smartphone erscheint „USB-Debugging zulassen?“. Setze den Haken bei **Von diesem Computer immer zulassen** und tippe auf **Zulassen**.

Es geht auch ohne Kabel: In den Entwickleroptionen schaltest du **Debugging über WLAN** ein. In Android Studio wählst du dann im Geräte-Menü **Pair Devices Using Wi-Fi** und scannst den QR-Code.

## 5. App bauen und installieren

1. Oben in der Werkzeugleiste wählst du im Geräte-Menü (neben **app**) dein Smartphone aus.
2. Klicke auf den grünen **Play-Button ▶ (Run 'app')**.
3. Android Studio baut die App, installiert sie und startet sie auf dem Smartphone. Danach findest du **Kilocoach** ganz normal in der App-Übersicht. Das Kabel kannst du dann abziehen.

Die App ist jetzt eine sogenannte Debug-Version mit einem Schlüssel, den Android Studio auf deinem PC erzeugt hat. Für den eigenen Gebrauch ist das völlig in Ordnung.

## 6. Später aktualisieren

1. Hol dir den neuen Stand. Bei **Variante B** geht das über **Git → Pull…** (oder `Strg+T`), bei **Variante A** lädst du die ZIP neu und entpackst sie in denselben Ordner.
2. Verbinde das Smartphone und klicke wieder auf **▶**. Deine Daten bleiben erhalten.

**Wichtig:** Die Daten bleiben nur erhalten, wenn du **vom selben PC** aus installierst. Ein anderer PC hat einen anderen Debug-Schlüssel. Android lehnt das Update dann ab, und du müsstest die App deinstallieren, wobei die Daten verloren gehen. Sichere vorher mit **Daten exportieren (JSON)** (unter **Mehr → Einstellungen**, Bereich **Daten**) ein Backup und spiele es danach mit **Daten importieren** wieder ein (siehe [Nutzungsanleitung](ANLEITUNG-NUTZUNG.md)).

## 7. Optionale Funktionen

- **KI-Schätzung per Foto:** Dafür brauchst du einen eigenen API-Key, entweder von OpenRouter (es gibt kostenlose Modelle) oder von Google Gemini. Du trägst ihn in der App unter den Einstellungen ein. Er wird verschlüsselt auf dem Gerät gespeichert. **Gemini Nano** läuft direkt auf dem Gerät ohne Key, aber nur auf unterstützten Smartphones, z. B. neueren Pixel-Modellen.
- **Schritte:** Sie kommen über **Health Connect** von Google Fit. Die App fragt beim Einrichten nach der Berechtigung.

## Probleme?

| Problem | Lösung |
|---|---|
| Das Smartphone erscheint nicht im Geräte-Menü | Kabel tauschen, USB-Debugging aus- und wieder einschalten, den Dialog „USB-Debugging zulassen?“ bestätigen. Unter Windows hilft manchmal der [Google-USB-Treiber](https://developer.android.com/studio/run/win-usb). |
| Fehler beim Sync wie „SDK location not found“ oder „missing platform“ | **Tools → SDK Manager** öffnen, unter **SDK Platforms** die verlangte API-Version anhaken und auf **Apply** klicken. Danach **File → Sync Project with Gradle Files**. |
| Seltsame Build-Fehler nach einem Update | **Build → Clean Project**, danach wieder ▶. Hilft das nicht: **File → Invalidate Caches… → Invalidate and Restart**. |
| „INSTALL_FAILED_UPDATE_INCOMPATIBLE“ | Die App wurde von einem anderen PC installiert (siehe Abschnitt 6): Backup exportieren, App deinstallieren, neu installieren, Backup importieren. |
| Der erste Sync dauert sehr lange | Das ist normal, beim ersten Mal wird viel heruntergeladen. Danach geht es schnell. |
