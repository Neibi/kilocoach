// Diese Datei definiert das Interface für Export (JSON, CSV) und Import von Sicherungen samt Vorschau und Import-Ergebnis.
// Implementiert wird es in core-data (JsonBackupService, Aufgabe 07), nur das Interface liegt hier (D-44).
// Genutzt wird es von der Export-/Import-Oberfläche (DataViewModel in feature-profile, Aufgabe 11); Vorschau-Typen stehen in ImportPreview.kt.
package de.apps.kilocoach.domain.repository

import java.io.InputStream
import java.io.OutputStream

/** Wie ein Import mit den vorhandenen Daten umgeht ([D4], D-11). */
enum class ImportMode { REPLACE, MERGE }

/** Sicherung und Wiederherstellung. Der API-Key ist nie Teil des Exports. */
interface BackupService {
    /** Schreibt alle Daten als JSON (Schema v1) nach [out]. Der Stream wird nicht geschlossen. */
    suspend fun exportJson(out: OutputStream)

    /** Liest [input] und liefert eine Vorschau, ohne etwas zu ändern. Wirft bei ungültigen Dateien nicht. */
    suspend fun preview(input: InputStream): ImportPreview

    /**
     * Importiert [input] im [mode]. Ungültige Dateien führen zu [BackupImportException] ohne Datenänderung und
     * ohne Sicherheits-Backup; gültige Dateien werden vorher durch ein Sicherheits-Backup abgesichert (D-11).
     */
    suspend fun import(input: InputStream, mode: ImportMode): ImportResult

    /**
     * Schreibt ein ZIP mit genau vier CSV-Dateien (`tage.csv`, `mahlzeiten.csv`, `aktivitaeten.csv`, `gewichte.csv`) nach [out]
     * (D-27, D-79). Der Stream wird nicht geschlossen. Nur zum Lesen in Tabellen, es gibt keinen CSV-Import.
     */
    suspend fun exportCsv(out: OutputStream)
}
