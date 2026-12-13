// Diese Datei enthält die erlaubten Schnellmengen für Getränke (0,02 bis 1 l), die Tagesobergrenze und die Rechnung "Menge addieren" in ml (D-78).
// Sie wird von DrinkTypeValidator, den Mappern in core-data (Import/Export, Standard für alte Daten), den Seeds und dem DrinksViewModel (feature-intake) genutzt.
// Gerechnet wird in ganzen Millilitern, damit keine Gleitkomma-Abweichungen entstehen; Liter sind nur die Darstellung im IntakeEntry.
package de.apps.kilocoach.domain.intake

import kotlin.math.roundToInt

object DrinkAmounts {
    /** Feste Auswahl der Schnellmengen in ml: 0,02 / 0,1 / 0,2 / 0,33 / 0,4 / 0,5 / 0,7 / 0,75 / 1 l. 20 ml (2 cl) kam mit D-106 dazu; ein Doppelter sind zwei Tipper. */
    val ALLOWED_ML: List<Int> = listOf(20, 100, 200, 330, 400, 500, 700, 750, 1000)

    /** Standard für bestehende Getränketypen ohne gespeicherte Mengen (Migration, alte Sicherungen): 0,2 / 0,33 / 0,5 l. */
    val DEFAULT_ML: List<Int> = listOf(200, 330, 500)

    /** Obergrenze je Getränk und Tag in ml (10 l). */
    const val MAX_ML_PER_DAY = 10_000

    /** Mindestens eine und nur erlaubte Mengen, ohne Doppelte. */
    fun isValid(amountsMl: List<Int>): Boolean =
        amountsMl.isNotEmpty() && amountsMl.all { it in ALLOWED_ML } && amountsMl.distinct().size == amountsMl.size

    /** Bereinigt eine Auswahl (z. B. aus einer Importdatei): nur erlaubte Mengen, aufsteigend; leer ergibt [DEFAULT_ML]. */
    fun sanitize(amountsMl: List<Int>): List<Int> =
        ALLOWED_ML.filter { it in amountsMl }.ifEmpty { DEFAULT_ML }

    /** Neue Tagesmenge in Litern nach dem Antippen von [addMl]; bei mehr als 10 l bleibt es bei 10 l. */
    fun addLiters(currentLiters: Double, addMl: Int): Double =
        minOf((currentLiters * 1000).roundToInt() + addMl, MAX_ML_PER_DAY) / 1000.0

    /** Anzeige einer Menge mit Dezimalkomma ohne überflüssige Nullen (0,33 / 0,5 / 1). */
    fun formatLiters(liters: Double): String =
        java.math.BigDecimal.valueOf((liters * 1000).roundToInt().toLong(), 3).stripTrailingZeros().toPlainString().replace('.', ',')

    fun formatMl(ml: Int): String = formatLiters(ml / 1000.0)
}
