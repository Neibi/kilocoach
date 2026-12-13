// Diese Datei enthält die Anzeigeformate des Gewicht-Tabs (kg, kg/Woche, Datum) mit fester deutscher Locale.
// Sie wird von WeightScreen und WeightEditDialog genutzt; die Werte kommen ungerundet aus WeightViewModel (WeightTrend in core-domain),
// gerundet wird nur hier (D-15).
package de.apps.kilocoach.weight

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMANY)

private const val DASH = "–"

/** Zahl mit einer Nachkommastelle und Dezimalkomma, z. B. „79,6“ (auch für das Eingabefeld). */
fun formatOneDecimal(value: Double): String = String.format(Locale.GERMANY, "%.1f", value)

/** Gewicht mit Einheit, z. B. „79,6 kg“; `null` ergibt „–“. */
fun formatKg(value: Double?): String = if (value == null) DASH else "${formatOneDecimal(value)} kg"

/** Wochenveränderung mit zwei Nachkommastellen und Vorzeichen (+ bzw. U+2212), z. B. „−0,40 kg/Woche“; `null` ergibt „–“. */
fun formatWeeklyChange(value: Double?): String {
    if (value == null) return DASH
    val magnitude = String.format(Locale.GERMANY, "%.2f", Math.abs(value))
    val sign = when {
        magnitude == "0,00" -> ""
        value < 0 -> "−"
        else -> "+"
    }
    return "$sign$magnitude kg/Woche"
}

/** Datum als TT.MM.JJJJ. */
fun formatDate(date: LogicalDate): String = DATE_FORMAT.format(date.value)

private val CHART_DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.", Locale.GERMANY)

/** X-Beschriftung des Diagramms: Epoch-Tag als TT.MM. */
fun formatChartDay(epochDay: Double): String = CHART_DATE_FORMAT.format(java.time.LocalDate.ofEpochDay(epochDay.toLong()))

/** Y-Beschriftung des Diagramms: eine Nachkommastelle bei Schritten unter 1, sonst ganze Zahl. */
fun formatChartKg(value: Double, step: Double): String =
    if (step < 1.0) formatOneDecimal(value) else String.format(Locale.GERMANY, "%.0f", value)
