// Diese Datei enthält die Anzeigeformate des Profils (kg, BMI, Datum, Eingabetext) mit fester deutscher Locale.
// Sie wird von ProfileScreen und den Profil-Tests genutzt; es werden nur gerundete
// Anzeigewerte erzeugt, gerechnet wird in core-domain.
package de.apps.kilocoach.profile

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMANY)

/** Zahl mit einer Nachkommastelle und Dezimalkomma, z. B. „79,0“ (kg, BMI [E2]). */
fun formatOneDecimal(value: Double): String = String.format(Locale.GERMANY, "%.1f", value)

/** Gewicht mit Einheit, z. B. „79,0 kg“. */
fun formatKg(value: Double): String = "${formatOneDecimal(value)} kg"

/** Datum als TT.MM.JJJJ. */
fun formatDate(date: LogicalDate): String = DATE_FORMAT.format(date.value)
