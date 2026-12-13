// Diese Datei ist ein In-Memory-FoodCatalog für Tests anderer Module (Aufgaben 26, 26a); er nutzt denselben FoodMatchRanker wie die echte Datenbank.
// Eingabe ist die Liste der FoodItems im Konstruktor; es gibt keine Datenbank und keine Normalisierung außer der des Rankers; der Code-Filter von search wirkt vor dem Ranking.
// Verwendet wird sie über testFixtures(project(":core-domain")).
package de.apps.kilocoach.domain.food

class FakeFoodCatalog(private val items: List<FoodItem> = emptyList()) : FoodCatalog {
    override suspend fun search(query: String, limit: Int, codePrefixes: Set<Char>?): List<FoodItem> =
        FoodMatchRanker.rank(query, items.filter { codePrefixes == null || it.blsCode.firstOrNull() in codePrefixes }).take(limit)

    override suspend fun bestMatch(name: String): FoodItem? = FoodMatchRanker.rank(name, items, strict = true).firstOrNull()
}
