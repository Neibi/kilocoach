// Diese Datei enthält die reinen Formatregeln des CSV-Exports: Trennzeichen, Anführungszeichen, Dezimalkomma, Datum und Uhrzeit.
// Sie bekommt fertige Werte von CsvExporter und liefert Text; Datumsformate nutzen immer die deutsche Schreibweise (D-27).
// Außer CsvExporter nutzt sie niemand, sie hat keinen Android- und keinen Datenbankbezug.
package de.apps.kilocoach.data.backup

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object CsvFormat {
    const val SEPARATOR = ';'
    const val LINE_END = "\r\n"
    val BOM: String = 0xFEFF.toChar().toString()

    private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

    /** Feld in Anführungszeichen, wenn es `;`, `"` oder einen Zeilenumbruch enthält; `"` wird verdoppelt. */
    fun field(text: String): String =
        if (text.any { it == SEPARATOR || it == '"' || it == '\n' || it == '\r' }) "\"" + text.replace("\"", "\"\"") + "\"" else text

    fun date(d: LogicalDate): String = dateFormat.format(d.value)

    fun time(t: Instant, zone: ZoneId): String = timeFormat.format(t.atZone(zone))

    /** Eine Nachkommastelle mit Komma, ohne Tausenderpunkt (z. B. `80,5`). */
    fun decimal1(value: Double): String = String.format(Locale.ROOT, "%.1f", value).replace('.', ',')

    /** Eine Zeile aus [fields] (Felder werden hier maskiert). */
    fun row(vararg fields: String): String = fields.joinToString(SEPARATOR.toString()) { field(it) } + LINE_END

    /** Datei als Bytes: BOM, Kopfzeile, Zeilen; UTF-8. */
    fun file(header: List<String>, rows: List<String>): ByteArray =
        (BOM + header.joinToString(SEPARATOR.toString()) + LINE_END + rows.joinToString("")).toByteArray(Charsets.UTF_8)
}
