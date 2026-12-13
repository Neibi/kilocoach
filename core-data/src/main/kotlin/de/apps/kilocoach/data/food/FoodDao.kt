// Diese Datei enthält das DAO der Katalogdatenbank: Präfixsuche über die FTS-Tabelle (auch auf BLS-Gruppen beschränkbar), Seed-Version lesen und den Katalog in einer Transaktion ersetzen.
// Die MATCH-Ausdrücke baut buildMatchQuery aus den normalisierten Wörtern; FoodCatalogSeeder und RoomFoodCatalog rufen das DAO auf.
// Es gibt nur lesenden Zugriff für die App, geschrieben wird allein vom Seeder.
package de.apps.kilocoach.data.food

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import de.apps.kilocoach.domain.food.FoodNameNormalizer

@Dao
abstract class FoodDao {
    /** Kandidaten, deren normalisierte Bezeichnung alle Wörter von [match] als Präfix enthält; kurze Namen zuerst. */
    @Query(
        "SELECT f.* FROM food_item f JOIN food_item_fts ON f.rowid = food_item_fts.rowid " +
            "WHERE food_item_fts MATCH :match ORDER BY length(f.normalizedName), f.code LIMIT :limit",
    )
    abstract suspend fun searchFts(match: String, limit: Int): List<FoodItemEntity>

    /** Wie [searchFts], aber nur Einträge, deren Code mit einem der [groups] (Einzelbuchstaben) beginnt (D-106). */
    @Query(
        "SELECT f.* FROM food_item f JOIN food_item_fts ON f.rowid = food_item_fts.rowid " +
            "WHERE food_item_fts MATCH :match AND substr(f.code, 1, 1) IN (:groups) ORDER BY length(f.normalizedName), f.code LIMIT :limit",
    )
    abstract suspend fun searchFtsInGroups(match: String, groups: List<String>, limit: Int): List<FoodItemEntity>

    @Query("SELECT COUNT(*) FROM food_item")
    abstract suspend fun count(): Int

    @Query("SELECT value FROM food_meta WHERE `key` = 'asset_version'")
    abstract suspend fun assetVersion(): Int?

    @Query("DELETE FROM food_item")
    protected abstract suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertAll(items: List<FoodItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun setMeta(meta: FoodMetaEntity)

    /** Ersetzt den gesamten Katalog und die Seed-Version atomar. */
    @Transaction
    open suspend fun replaceAll(items: List<FoodItemEntity>, version: Int) {
        deleteAll()
        insertAll(items)
        setMeta(FoodMetaEntity("asset_version", version))
    }

    companion object {
        /** `wort1* wort2*` aus den normalisierten Wörtern (nur Buchstaben und Ziffern, daher kein Escaping nötig); `null` ohne Wörter. */
        fun buildMatchQuery(query: String): String? =
            FoodNameNormalizer.words(query).takeIf { it.isNotEmpty() }?.joinToString(" ") { "$it*" }
    }
}
