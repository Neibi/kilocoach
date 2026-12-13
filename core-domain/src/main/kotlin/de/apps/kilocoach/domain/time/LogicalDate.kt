// Diese Datei definiert LogicalDate, den logischen Kalendertag (Tageswechsel 03:00, [T1]).
// Erzeugt wird er von LogicalDay.of und ObserveCurrentLogicalDate; Einträge speichern ihn explizit.
// Genutzt wird er von LogicalWeek sowie später von Repositories, Use Cases und Features.
package de.apps.kilocoach.domain.time

import java.time.LocalDate

/**
 * Logischer Tag nach [T1]: ein Kalenderdatum, dessen Wechsel um 03:00 Ortszeit stattfindet.
 * Als `value class` in Listen, Sets und Map-Schlüsseln verwendbar (Gleichheit über [value]).
 */
@JvmInline
value class LogicalDate(val value: LocalDate) : Comparable<LogicalDate> {

    fun plusDays(days: Long): LogicalDate = LogicalDate(value.plusDays(days))

    fun minusDays(days: Long): LogicalDate = LogicalDate(value.minusDays(days))

    override fun compareTo(other: LogicalDate): Int = value.compareTo(other.value)

    /** ISO-Format, z. B. `2026-06-10`. */
    override fun toString(): String = value.toString()

    companion object {
        /** Liest ein ISO-Datum (`yyyy-MM-dd`); wirft bei ungültigem Text eine `DateTimeParseException`. */
        fun parse(text: String): LogicalDate = LogicalDate(LocalDate.parse(text))
    }
}
