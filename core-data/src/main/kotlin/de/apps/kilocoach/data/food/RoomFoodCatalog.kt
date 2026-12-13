// Diese Datei implementiert FoodCatalog über die Katalogdatenbank: FTS-Präfixsuche mit bis zu 200 Kandidaten für die Suche und 50 für bestMatch (optional nur BLS-Gruppen wie N/P für Getränke, D-106), danach FoodMatchRanker aus core-domain.
// Eingaben sind Suchtext bzw. KI-Name; sie werden mit derselben FoodNameNormalizer-Funktion normalisiert wie beim Befüllen durch FoodCatalogSeeder.
// AppContainer stellt sie bereit, die Features nutzen nur das Interface FoodCatalog.
package de.apps.kilocoach.data.food

import de.apps.kilocoach.domain.food.FoodCatalog
import de.apps.kilocoach.domain.food.FoodItem
import de.apps.kilocoach.domain.food.FoodMatchRanker

class RoomFoodCatalog(private val dao: FoodDao) : FoodCatalog {
    override suspend fun search(query: String, limit: Int, codePrefixes: Set<Char>?): List<FoodItem> {
        val match = FoodDao.buildMatchQuery(query) ?: return emptyList()
        // Der Gruppenfilter greift schon in SQL, damit die 50 Kandidaten nicht von Nicht-Getränken verdrängt werden (D-106).
        val candidates = if (codePrefixes == null) dao.searchFts(match, SEARCH_CANDIDATES)
        else dao.searchFtsInGroups(match, codePrefixes.map { it.toString() }, SEARCH_CANDIDATES)
        return FoodMatchRanker.rank(query, candidates.map { it.toDomain() }).take(limit)
    }

    override suspend fun bestMatch(name: String): FoodItem? {
        val match = FoodDao.buildMatchQuery(name) ?: return null
        return FoodMatchRanker.rank(name, dao.searchFts(match, MATCH_CANDIDATES).map { it.toDomain() }, strict = true).firstOrNull()
    }

    private fun FoodItemEntity.toDomain() = FoodItem(code, name, kcalPer100g)

    private companion object {
        /** Kandidaten der freien Suche; entspricht [FoodCatalog.SEARCH_LIMIT] (D-106). */
        const val SEARCH_CANDIDATES = FoodCatalog.SEARCH_LIMIT

        /** Kandidaten des strengen Abgleichs für Fotos ([bestMatch], D-88). */
        const val MATCH_CANDIDATES = 50
    }
}
