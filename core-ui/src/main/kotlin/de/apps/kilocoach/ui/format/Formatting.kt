// Diese Datei enthält die reinen Formatierer für die UI: kcal-Anzeige und Parsen deutscher Dezimalzahlen.
// Eingaben sind Zahlen bzw. Texte aus Eingabefeldern; genutzt werden sie von KcalText und NumberField
// (core-ui) sowie später von den Feature-Screens. Sie hängen nicht von der Gerätesprache ab.
package de.apps.kilocoach.ui.format

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private const val MINUS_SIGN = '−'

private val kcalSymbols = DecimalFormatSymbols(Locale.GERMANY)

/**
 * Formatiert [value] als „1.530 kcal“ (Tausenderpunkt wie de-DE, normales Leerzeichen vor „kcal“).
 * Das Minuszeichen ist immer U+2212. Mit [signed] bekommen positive Werte ein „+“; 0 bleibt „0 kcal“.
 * Mit `includeUnit = false` entfällt „ kcal“ (kompakte Zellen, z. B. „−1.250“).
 * Die Locale ist fest `Locale.GERMANY`, damit die Ausgabe nicht vom Gerät abhängt.
 */
fun formatKcal(value: Int, signed: Boolean = false, includeUnit: Boolean = true): String {
    // Long, damit Int.MIN_VALUE beim Betrag nicht überläuft; DecimalFormat ist nicht threadsicher, daher je Aufruf.
    val digits = DecimalFormat("#,##0", kcalSymbols).format(kotlin.math.abs(value.toLong()))
    val sign = when {
        value < 0 -> MINUS_SIGN.toString()
        signed && value > 0 -> "+"
        else -> ""
    }
    return if (includeUnit) "$sign$digits kcal" else "$sign$digits"
}

private val decimalPattern = Regex("""-?(\d+[.,]?\d*|[.,]\d+)""")

/**
 * Liest eine Dezimalzahl in deutscher oder punktierter Schreibweise („80,5“, „80.5“, „80“, „-3,5“).
 * Der Text wird getrimmt. Erlaubt sind nur ASCII-Ziffern, ein optionales führendes Minus und höchstens ein
 * Trennzeichen („,“ oder „.“); „,5“ und „5,“ gelten als 0,5 bzw. 5,0. Leer, „8,0,1“, „1,2.3“ und „abc“
 * ergeben `null`.
 * Tausenderpunkte werden bewusst nicht unterstützt, sonst wäre „80.5“ mehrdeutig.
 */
fun parseDecimalDe(text: String): Double? {
    val trimmed = text.trim()
    if (!decimalPattern.matches(trimmed)) return null
    return trimmed.replace(',', '.').toDoubleOrNull()
}
