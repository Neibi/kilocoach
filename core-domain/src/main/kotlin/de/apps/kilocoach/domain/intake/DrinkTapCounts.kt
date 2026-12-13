// Diese Datei enthält die reine Logik des Klickzählers je Getränkemenge (D-101): Karte ml -> Anzahl der Tipps, nur Anzahl 1..999.
// Eingaben sind die Zähler eines IntakeEntry (drinkTaps) und die getippte Menge; Rohwerte aus Datenbank oder Backup werden normalisiert.
// Genutzt wird sie von SaveDrinks, den Mappern in core-data (DrinkTapsCodec, DtoMapper) und später vom DrinksViewModel (feature-intake).
package de.apps.kilocoach.domain.intake

object DrinkTapCounts {
    /** Obergrenze je Menge. */
    const val MAX_COUNT = 999

    /** Erhöht den Zähler der Menge [ml] um 1 (höchstens [MAX_COUNT]); [ml] <= 0 ändert nichts. */
    fun add(counts: Map<Int, Int>, ml: Int): Map<Int, Int> {
        if (ml <= 0) return normalize(counts)
        return normalize(counts + (ml to (count(counts, ml) + 1)))
    }

    /** Entfernt Einträge mit ml <= 0 oder Anzahl <= 0 und kappt die Anzahl auf [MAX_COUNT]. */
    fun normalize(raw: Map<Int, Int>): Map<Int, Int> =
        raw.filter { (ml, n) -> ml > 0 && n > 0 }.mapValues { minOf(it.value, MAX_COUNT) }

    /** Zähler der Menge [ml], 0 wenn nicht vorhanden. */
    fun count(counts: Map<Int, Int>, ml: Int): Int = counts[ml] ?: 0
}
