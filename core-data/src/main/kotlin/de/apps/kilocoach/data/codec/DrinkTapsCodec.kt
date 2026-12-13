// Diese Datei wandelt die Klickzähler eines Getränke-Eintrags (D-101) in Text der Room-Spalte `drinkTaps` ("330:2,500:1") und zurück.
// Eingaben sind die Zähler-Map ml -> Anzahl bzw. der Spaltentext; ungültige Teile werden verworfen, nie eine Exception.
// Genutzt wird sie von mapper/Mappers.kt; leere Zähler werden als `null` gespeichert.
package de.apps.kilocoach.data.codec

import de.apps.kilocoach.domain.intake.DrinkTapCounts

object DrinkTapsCodec {
    /** `null` bei leeren (nach Normalisierung) Zählern, sonst "ml:Anzahl" aufsteigend nach ml, durch Komma getrennt. */
    fun encode(counts: Map<Int, Int>): String? =
        DrinkTapCounts.normalize(counts).toSortedMap().entries.joinToString(",") { "${it.key}:${it.value}" }.ifEmpty { null }

    /** Leere Map bei `null`, leerem Text oder Müll; einzelne ungültige Teile werden übersprungen. */
    fun decode(text: String?): Map<Int, Int> {
        if (text.isNullOrBlank()) return emptyMap()
        val raw = text.split(',').mapNotNull { part ->
            val (ml, n) = part.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
            (ml.trim().toIntOrNull() ?: return@mapNotNull null) to (n.trim().toIntOrNull() ?: return@mapNotNull null)
        }.toMap()
        return DrinkTapCounts.normalize(raw)
    }
}
