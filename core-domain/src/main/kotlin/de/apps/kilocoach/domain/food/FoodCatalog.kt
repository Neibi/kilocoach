// Diese Datei definiert das Interface FoodCatalog, den schreibgeschützten Zugriff auf den Nährwertkatalog (BLS, D-59).
// Implementiert wird es von RoomFoodCatalog (core-data) und FakeFoodCatalog (testFixtures); AppContainer verdrahtet es.
// Genutzt wird es von den Features intake (26, 26a) für die Suche und den automatischen Abgleich von KI-Bestandteilen sowie für die Getränkesuche (D-106, Filter DRINK_GROUPS).
package de.apps.kilocoach.domain.food

interface FoodCatalog {
    /**
     * Freie Suche (Wortanfänge, Normalisierung wie [FoodNameNormalizer]); beste Treffer zuerst, höchstens [limit].
     * Ist [codePrefixes] gesetzt, kommen nur Einträge, deren BLS-Code mit einem dieser Buchstaben beginnt (z. B. [DRINK_GROUPS], D-106).
     */
    suspend fun search(query: String, limit: Int = SEARCH_LIMIT, codePrefixes: Set<Char>? = null): List<FoodItem>

    /** Bester Treffer für einen KI-Namen oder `null`, wenn kein Eintrag alle Wörter enthält (dann gilt der KI-Wert). */
    suspend fun bestMatch(name: String): FoodItem?

    companion object {
        /** Höchstzahl der Treffer der freien Suche (D-106); bei genau so vielen zeigt die Oberfläche „Weitere Treffer“. */
        const val SEARCH_LIMIT = 200

        /** BLS-Gruppen der Getränke: N = alkoholfreie, P = alkoholische Getränke (D-106); Filter der Getränkesuche. */
        val DRINK_GROUPS: Set<Char> = setOf('N', 'P')
    }
}
