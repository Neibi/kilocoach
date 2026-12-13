// Diese Datei definiert die Room-Tabellen der Katalogdatenbank: FoodItemEntity (BLS-Code, Bezeichnung, normalisierte Bezeichnung, kcal/100 g),
// die FTS4-Tabelle FoodItemFts auf der normalisierten Bezeichnung und FoodMetaEntity (Schlüssel/Wert, hält die Seed-Version).
// FoodCatalogSeeder schreibt sie, FoodDao liest sie; FoodDatabase fasst sie zusammen.
package de.apps.kilocoach.data.food

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

@Entity(tableName = "food_item")
data class FoodItemEntity(
    @PrimaryKey val code: String,
    val name: String,
    val normalizedName: String,
    val kcalPer100g: Double,
)

/** Volltextindex über [FoodItemEntity.normalizedName]; Room hält ihn per Trigger synchron. */
@Fts4(contentEntity = FoodItemEntity::class)
@Entity(tableName = "food_item_fts")
data class FoodItemFts(val normalizedName: String)

@Entity(tableName = "food_meta")
data class FoodMetaEntity(@PrimaryKey val key: String, val value: Int)
