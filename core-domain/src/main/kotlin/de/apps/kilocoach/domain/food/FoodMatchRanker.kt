// Diese Datei ordnet Katalogkandidaten zu einem gesuchten Namen (D-59): Kandidat nur, wenn jedes Suchwort als Wortanfang vorkommt.
// Eingaben sind der Suchtext und die Kandidatenliste (aus RoomFoodCatalog oder FakeFoodCatalog); die Ausgabe ist sortiert.
// Rangfolge: ganze Wörter vor bloßen Wortanfängen (Butter vor Butterreis), Treffer am Namensanfang, weniger Zusatzwörter, zubereitet vor roh, kürzere Bezeichnung, BLS-Code. Im strikten Modus (bestMatch) fallen Beilagen- und Kompositum-Treffer weg. Genutzt von beiden FoodCatalog-Implementierungen.
package de.apps.kilocoach.domain.food

object FoodMatchRanker {
    /** Wortanfänge, die einen zubereiteten Zustand anzeigen (roh gegen gekocht ist der größte Fehler, Faktor 2-3). */
    val PREPARED_PREFIXES = listOf("gekocht", "gegart", "gebraten", "zubereitet")

    /** Zahlen und Kürzel („30“, „i“, „tr“) zählen nicht als Zusatzwörter; BLS-Namen hängen oft Fettstufen an. */
    private fun isContentWord(word: String) = word.length > 2 && !word.all { it.isDigit() }

    /** Verbindungswörter: steht der Suchbegriff erst dahinter, ist er nur Beilage („Vollkornbrot mit Quark“). */
    private val CONNECTORS = setOf("mit", "in", "auf", "und")

    /** Ab so vielen Restbuchstaben gilt ein längeres Wort als anderes Lebensmittel („Vollmilch|pulver“). */
    private const val MAX_COMPOUND_REST = 6

    /**
     * Ordnet [candidates] zu [query]. Mit [strict] (für den automatischen Abgleich, `bestMatch`) fallen zusätzlich Kandidaten weg, bei denen
     * der Suchbegriff nur Beilage oder Teil eines anderen Lebensmittels ist: „falscher Treffer ist schlimmer als keiner“. Die freie Suche
     * ([strict] = false) muss Teileingaben („vollmi“) weiter finden.
     */
    fun rank(query: String, candidates: List<FoodItem>, strict: Boolean = false): List<FoodItem> {
        val q = FoodNameNormalizer.words(query)
        if (q.isEmpty()) return emptyList()
        return candidates
            .map { it to FoodNameNormalizer.words(it.name) }
            .filter { (_, words) -> q.all { qw -> words.any { it.startsWith(qw) } } }
            .filter { (item, words) -> !strict || isPlainMatch(q, item.name, words) }
            .sortedWith(
                compareBy<Pair<FoodItem, List<String>>> { (_, w) -> -q.count { it in w } }
                    .thenBy { (_, w) -> w.indexOfFirst { word -> q.any { word.startsWith(it) } } }
                    .thenBy { (_, w) -> maxOf(0, w.count(::isContentWord) - q.size) }
                    .thenBy { (_, w) -> if (w.any { word -> PREPARED_PREFIXES.any { word.startsWith(it) } }) 0 else 1 }
                    .thenBy { (item, _) -> FoodNameNormalizer.normalize(item.name).length }
                    .thenBy { (item, _) -> item.blsCode },
            )
            .map { it.first }
    }

    private fun isPlainMatch(q: List<String>, rawName: String, words: List<String>): Boolean {
        val connector = words.indexOfFirst { it in CONNECTORS }
        if (connector >= 0 && q.all { qw -> words.indexOfFirst { it.startsWith(qw) } > connector }) return false
        // Kein anderes Lebensmittel als langes Kompositum: Wort ist gleich oder nur kurz länger als der Suchbegriff.
        if (q.any { qw -> words.none { it == qw || (it.startsWith(qw) && it.length - qw.length < MAX_COMPOUND_REST) } }) return false
        // Bindestrich-Kompositum („Haferflocken-Nussplätzchen“): alle Teile müssen zur Suche passen.
        for (token in rawName.split(Regex("[\\s,;()/]+"))) {
            if ('-' !in token) continue
            val parts = FoodNameNormalizer.words(token)
            val hits = parts.map { part -> q.any { part.startsWith(it) } }
            if (hits.any { it } && !hits.all { it }) return false
        }
        return true
    }
}
