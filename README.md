# Kilocoach

[![Build](https://github.com/dgi-ct/kilocoach/actions/workflows/build.yml/badge.svg)](https://github.com/dgi-ct/kilocoach/actions/workflows/build.yml)

Das Projekt Kilocoach ist als Beispiel für einen Vibecoding-Artikel im Magazin c't entstanden. Den Code haben KI-Modelle geschrieben und die Inhalte dieses Repositorys stammen nahezu vollständig von der KI. Die entstandene App und ihre Funktionen haben wir auf mehreren Geräten manuell getestet: Auf einem Pixel 6, einem Samsung Galaxy S23 und einem Pixel 11 Pro.  

Kilocoach ist eine private Android-App für die **Kalorienbilanz**. Sie zieht vom täglichen Verbrauch (Grundumsatz × Alltagsfaktor + Aktivitäten) die Zufuhr (Mahlzeiten und Getränke) ab. Daraus entstehen die Bilanz für den Tag und die Woche, ein geglätteter Gewichtstrend und eine Prognose zum Zielgewicht.

- Mahlzeiten manuell, aus der eigenen Gerichteliste, mit Zutaten, per **Foto mit KI-Schätzung** oder per **Barcode** (Open Food Facts)
- Nährwerte aus dem **Bundeslebensmittelschlüssel (BLS) 4.0**, lokal in der App
- Getränke mit Favoriten und Mengen-Buttons
- Aktivitäten nach MET-Werten, Schritte optional über **Health Connect**
- Gewichtsverlauf mit Trend, Wochenübersicht, Tagescheck und Streak (Serie erfolgreicher Tage)
- Alle Daten bleiben auf dem Gerät. Es gibt kein Konto und keine Cloud. Netzwerkzugriff gibt es nur für die optionale KI-Schätzung (mit eigenem API-Key) und für die Barcode-Abfrage.

Die App ist auf Deutsch, braucht **Android 12 oder neuer** und ist ein Hobbyprojekt ohne Support oder Gewähr. Sie ersetzt keine medizinische oder ernährungsfachliche Beratung.

## Anleitungen

| Dokument | Inhalt |
|---|---|
| [Selbst bauen und installieren](docs/ANLEITUNG-BUILD.md) | Projekt klonen, in Android Studio öffnen, auf das eigene Smartphone bringen |
| [Nutzung der App](docs/ANLEITUNG-NUTZUNG.md) | Profil, Start-Dashboard, Mahlzeiten, Getränke, Aktivitäten, Tagescheck, Einstellungen |

Fertige APKs gibt es bewusst nicht. Wer die App nutzen will, baut sie selbst. Das dauert mit der Anleitung etwa 30 Minuten.

## Wie die App entstanden ist

Kilocoach wurde vollständig mit **Claude Code** (Anthropic) entwickelt: Claude hat geplant, programmiert und getestet, der Mensch hat entschieden und auf dem Gerät getestet. Die Arbeitsdokumente sind absichtlich mit veröffentlicht:

| Datei | Zweck |
|---|---|
| [docs/PROMPT.md](docs/PROMPT.md) | Der initiale Prompt, mit dem das Projekt begann |
| [CLAUDE.md](CLAUDE.md) | Arbeitsregeln für Claude (Ablauf, Architekturregeln, Definition of Done) |
| [docs/PROJECT.md](docs/PROJECT.md) | Anforderungen mit Kennungen wie [E3] |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Module und Schichten |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Alle Entscheidungen (D-1 bis D-115) in der Reihenfolge, in der sie fielen |
| [docs/ROADMAP.md](docs/ROADMAP.md), `docs/tasks/` | Aufgaben und Blöcke, in denen gebaut wurde |

Die Dokumente sind interne Arbeitsnotizen. Spätere Entscheidungen ersetzen frühere, und im Zweifel gilt der Code.

## Technik

Kotlin, Jetpack Compose, Material 3, Room, DataStore, manuelle Dependency Injection. Das Projekt hat mehrere Module: `core-domain` enthält die Formeln als reines Kotlin und ist vollständig getestet, dazu kommen `core-data`, `core-ui`, `feature-*` und `integration-*`. Jedes Modul hat eine eigene `README.md`.
Bei jedem Push baut GitHub Actions die App und führt Unit-Tests und Lint aus (`.github/workflows/build.yml`).

## Quellen

- **Bundeslebensmittelschlüssel (BLS) 4.0:** Max Rubner-Institut (2025): Bundeslebensmittelschlüssel (BLS), Version 4.0 – Deutsche Nährstoffdatenbank. Karlsruhe. Lizenz [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), DOI [10.25826/Data20251217-134202-0](https://doi.org/10.25826/Data20251217-134202-0). Änderung: Übernommen sind nur die Energiewerte (`core-data/src/main/assets/food/bls_4_0.tsv`, erzeugt mit `tools/bls/`).
- **Open Food Facts:** Produktdaten zur Barcode-Abfrage werden zur Laufzeit abgerufen. Die Daten stehen unter der [Open Database License](https://opendatacommons.org/licenses/odbl/1-0/), © Open Food Facts contributors.
- **MET-Werte der Aktivitäten:** Compendium of Physical Activities.

## Lizenz

Der Code steht unter der [MIT-Lizenz](LICENSE). Für die BLS-Daten gilt CC BY 4.0 (siehe Quellen).
