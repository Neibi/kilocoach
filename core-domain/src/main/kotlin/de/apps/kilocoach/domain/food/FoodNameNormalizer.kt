// Diese Datei normalisiert Lebensmittelnamen für Datenbank und Suche: Kleinschreibung, Umlaute aufgelöst, Satzzeichen zu Leerzeichen.
// Eingabe ist ein beliebiger Name (BLS-Bezeichnung oder Suchtext); dieselbe Funktion läuft beim Befüllen und beim Suchen (25a).
// FoodMatchRanker, FakeFoodCatalog sowie FoodCatalogSeeder und RoomFoodCatalog in core-data nutzen sie.
package de.apps.kilocoach.domain.food

object FoodNameNormalizer {
    /** Kleinschreibung, ä→ae, ö→oe, ü→ue, ß→ss, alles außer Buchstaben/Ziffern → Leerzeichen, Mehrfach-Leerzeichen zusammengefasst. */
    fun normalize(text: String): String {
        val sb = StringBuilder(text.length + 4)
        for (ch in text.lowercase()) {
            when {
                ch == 'ä' -> sb.append("ae")
                ch == 'ö' -> sb.append("oe")
                ch == 'ü' -> sb.append("ue")
                ch == 'ß' -> sb.append("ss")
                ch.isLetterOrDigit() -> sb.append(ch)
                else -> sb.append(' ')
            }
        }
        return sb.toString().trim().replace(Regex(" +"), " ")
    }

    /** Die Wörter des normalisierten Textes. */
    fun words(text: String): List<String> = normalize(text).split(' ').filter { it.isNotEmpty() }
}
