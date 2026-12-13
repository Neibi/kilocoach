// Diese Datei befüllt die Katalogdatenbank aus der Asset-TSV (code, name, kcal) in einer Transaktion, wenn sie leer ist oder BLS_ASSET_VERSION abweicht.
// Die Version steht in der Tabelle food_meta der Katalogdatenbank selbst, unabhängig von den Nutzereinstellungen; die normalisierte Bezeichnung entsteht mit FoodNameNormalizer.
// KilocoachApp startet den Seeder beim App-Start im Hintergrund (über AppContainer); wiederholte Läufe ändern nichts.
package de.apps.kilocoach.data.food

import de.apps.kilocoach.domain.food.FoodNameNormalizer
import java.io.InputStream

class FoodCatalogSeeder(
    private val db: FoodDatabase,
    private val assetOpener: () -> InputStream,
    private val version: Int = BLS_ASSET_VERSION,
) {
    /** Liefert `true`, wenn neu befüllt wurde. */
    suspend fun seedIfNeeded(): Boolean {
        val dao = db.foodDao()
        if (dao.assetVersion() == version && dao.count() > 0) return false
        val items = assetOpener().bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.drop(1).filter { it.isNotBlank() }.map(::parse).toList()
        }
        dao.replaceAll(items, version)
        return true
    }

    private fun parse(line: String): FoodItemEntity {
        val (code, name, kcal) = line.split('\t')
        return FoodItemEntity(code, name, FoodNameNormalizer.normalize(name), kcal.toDouble())
    }

    companion object {
        /** Erhöhen, wenn sich die Asset-Datei ändert; dann wird beim nächsten Start neu befüllt. */
        const val BLS_ASSET_VERSION = 1
    }
}
