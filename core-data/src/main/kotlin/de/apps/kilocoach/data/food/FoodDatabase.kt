// Diese Datei definiert die eigene, schreibgeschützte Katalogdatenbank food.db (Version 1, eigenes Schema-Verzeichnis), getrennt von der Nutzerdatenbank.
// Sie nimmt die BLS-Energiewerte auf, die FoodCatalogSeeder aus der Asset-TSV einliest; ein Wert fester Version steht in der Tabelle food_meta.
// AppContainer baut sie über build(); sie ist nicht Teil von Export und Import, „Ersetzen“ berührt sie nicht.
package de.apps.kilocoach.data.food

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FoodItemEntity::class, FoodItemFts::class, FoodMetaEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class FoodDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao

    companion object {
        const val FILE_NAME = "food.db"

        /** Baut die Datenbank; [name] `null` ergibt eine In-Memory-DB. Der Katalog wird bei Bedarf neu befüllt, daher ist destruktive Migration unkritisch. */
        fun build(context: Context, name: String? = FILE_NAME): FoodDatabase =
            (if (name == null) Room.inMemoryDatabaseBuilder(context.applicationContext, FoodDatabase::class.java)
            else Room.databaseBuilder(context.applicationContext, FoodDatabase::class.java, name))
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
