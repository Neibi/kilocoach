# 06 – Daten: DataStore-Einstellungen, SettingsPeriods, SecretStore (Keystore)

## Ziel
`core-data` liefert `SettingsRepository` (AppSettings im DataStore, Einstellungshistorie in Room) und einen `SecretStore`, der den API-Key AES-GCM-verschlüsselt ablegt (D-14).

## Umfang
### Enthalten
- `DataStoreSettingsRepository : SettingsRepository`: `AppSettings` (`startDate`, `targetWeightKg?`, `divergenceThresholdKg` Standard 1,0 [G6], `aiModelName` Standard leer bis Aufgabe 25, `portionFactorSmall` Standard 0,75 und `portionFactorLarge` Standard 1,25 (D-57, UI erst in Aufgabe 26), `updatedAt`) in einem Preferences-DataStore; `observe()`, `save(settings)` (Interface aus 04a, D-69).
- **Entscheidung SettingsPeriods: Room-Tabelle** (Entity/DAO liegen seit 05 vor). Begründung: gleiche Transaktions- und Export-Pfade wie alle übrigen Datensätze, Merge „pro `validFrom`“ (D-11) und „Ersetzen“ sind dort einfach; DataStore bleibt für skalare Werte.
- `observePeriods()`, `upsertPeriod(period)`: gibt es für `validFrom` schon eine Periode (Änderung am selben Tag), wird sie ersetzt (D-8, keine zwei Perioden pro Tag).
- `SecretCipher`-Interface (`encrypt(ByteArray)`, `decrypt(ByteArray)`), `AesGcmCipher(keyProvider)` (AES/GCM/NoPadding, 12-Byte-IV vorangestellt, 128-Bit-Tag), `KeystoreKeyProvider` (Alias `kilocoach_secret_key`, AndroidKeyStore, nicht exportierbar).
- `DataStoreSecretStore : SecretStore` mit eigenem DataStore (`secrets`), Chiffretext Base64. `get`/`put`/`clear`. Beschädigter oder nicht entschlüsselbarer Wert → `get` liefert `null`, kein Absturz, kein Log des Werts.
- README von `core-data` ergänzen.

### Ausdrücklich nicht enthalten
- Eingabemaske für den Key (25), Export (07: der Key ist ausdrücklich ausgeschlossen).
- Einstellungs-UI (09/10).

## Betroffene Module und Dateien
- `core-data/src/main/kotlin/de/apps/kilocoach/data/settings/DataStoreSettingsRepository.kt`, `SettingsKeys.kt`
- `core-data/src/main/kotlin/de/apps/kilocoach/data/repository/RoomSettingsPeriodSource.kt` (oder Teil von `DataStoreSettingsRepository`)
- `core-data/src/main/kotlin/de/apps/kilocoach/data/secret/SecretCipher.kt`, `AesGcmCipher.kt`, `KeystoreKeyProvider.kt`, `DataStoreSecretStore.kt`
- `core-data/src/test/kotlin/…/settings/SettingsRepositoryTest.kt`, `…/secret/DataStoreSecretStoreTest.kt`, `AesGcmCipherTest.kt`
- `core-data/src/androidTest/kotlin/…/secret/KeystoreKeyProviderTest.kt`, `core-data/README.md`

## Abhängigkeiten
- 04 (Interfaces `SettingsRepository`, `SecretStore`, Modelle), 05 (Room-DB mit `SettingsPeriodEntity`). READMEs: `core-domain/README.md`, `core-data/README.md`.

## Akzeptanzkriterien
1. [ ] Frischer Zustand: `observe()` liefert Standardwerte (Schwelle 1,0, `targetWeightKg` null, `startDate` null).
2. [ ] `upsertPeriod` mit bestehendem `validFrom` ersetzt statt zu duplizieren.
3. [ ] Der gespeicherte Wert im Secrets-DataStore enthält den Klartext nicht (Test mit Fake-Cipher und mit `AesGcmCipher` und Software-Schlüssel).
4. [ ] `AesGcmCipher`: gleicher Klartext zweimal verschlüsselt ergibt verschiedene Chiffretexte (zufällige IV); manipulierter Chiffretext → `get` = `null`.
5. [ ] `SecretStore.clear` entfernt den Wert, `get` danach `null`.
6. [ ] Kein API-Key in Logs, Testausgaben oder Strings der Codebasis.
7. [ ] Der androidTest für den echten Keystore existiert und ist in der README mit Startbefehl beschrieben.

## Testfälle
Automatisiert (Robolectric/JVM):
| Eingabe | Erwartung |
|---|---|
| `save(settings.copy(divergenceThresholdKg = 1.5))`, neuer Repository-Start auf derselben Datei | 1,5 |
| `upsertPeriod(06-01, 1.2, 300)`, `upsertPeriod(06-10, 1.3, 250)` | `observePeriods()` = 2 Einträge, aufsteigend |
| `upsertPeriod(06-10, 1.4, 250)` danach | weiterhin 2 Einträge, zweiter mit 1,4 |
| `put("k","sk-test-123")`, Rohwert aus dem DataStore lesen | enthält `sk-test-123` nicht |
| `put` dann `get` (AesGcmCipher mit `KeyGenerator`-Schlüssel) | `sk-test-123` |
| Chiffretext um 1 Byte ändern, `get` | `null` |
| `get("unbekannt")` | `null` |
Robolectric stellt keinen AndroidKeyStore bereit: Die Logik prüfen daher `Fake`-Cipher und `AesGcmCipher` mit Software-Schlüssel; der echte Keystore wird per androidTest und manuell geprüft.

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17) und virtuelles Gerät API 31 in Android Studio; später zusätzlich Pixel 6.
1. In Android Studio `:core-data:connectedDebugAndroidTest` für `KeystoreKeyProviderTest` ausführen → grün (Schlüssel wird angelegt, Roundtrip klappt, Neustart-Test liest zurück).
2. Auf API 31 wiederholen → ebenfalls grün (Keystore-Unterschiede älterer Versionen).

## Risiken
- `AppSettings.startDate` ist hier nullbar (siehe Risiko in 04).
- Keystore-Schlüssel kann nach Geräteänderungen ungültig werden (`KeyPermanentlyInvalidatedException`); `get` fängt das ab, die UI (25) fragt den Key dann erneut ab.
- DataStore- und Room-Schreibzugriffe sind nicht atomar; Reihenfolge so wählen, dass ein Abbruch keinen inkonsistenten Zustand hinterlässt (Aufgabe 09 schreibt das Profil zuletzt).

## Kontextbedarf
Klein: D-8, D-14, [G6], [D1], `core-domain/README.md`; Android-Doku zu AndroidKeyStore/AES-GCM beim Umsetzen prüfen (keine Annahmen aus dem Gedächtnis).

## Agent-Zuschnitt
- **Sonnet:** Repository, Cipher, SecretStore, Tests, androidTest.
- **Haiku:** SettingsKeys-Boilerplate, README.
- **Opus-Review:** Kein Klartext in Logs/Prefs; IV-Handling; Fehlerpfade liefern `null` statt Absturz; Entscheidung „Perioden in Room“ in DECISIONS als D-n festhalten.
