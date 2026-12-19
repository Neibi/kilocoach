// Diese Datei definiert die Room-Datenbank (Version 10, Schema-Export nach core-data/schemas) und ihre Fabrik. Die Migrationen 1 zu 2 (D-78), 2 zu 3 (D-90) 3 zu 4 (D-96) und 4 zu 5 (D-99) 5 zu 6 (D-101) 6 zu 7 (D-104) 7 zu 8 (D-110, Favorit je Getränkeart) 8 zu 9 (D-113, Herkunft und Favorit je Gericht) und 9 zu 10 (D-113, Aktivitäten nur noch MET) stehen als MIGRATION_1_2 bis MIGRATION_9_10 darin.
// Eingaben sind der Android-Context und die Liste der DatabaseSeeder, die :app beim Verdrahten übergibt.
// Genutzt wird sie von den Room*Repository-Klassen in data/repository und später von AppContainer in :app.
package de.apps.kilocoach.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import de.apps.kilocoach.data.db.dao.ActivityEntryDao
import de.apps.kilocoach.data.db.dao.ActivityTypeDao
import de.apps.kilocoach.data.db.dao.DayRecordDao
import de.apps.kilocoach.data.db.dao.DishDao
import de.apps.kilocoach.data.db.dao.DrinkTypeDao
import de.apps.kilocoach.data.db.dao.IntakeDao
import de.apps.kilocoach.data.db.dao.ProfileDao
import de.apps.kilocoach.data.db.dao.SettingsPeriodDao
import de.apps.kilocoach.data.db.dao.WeightDao
import de.apps.kilocoach.data.db.entity.ActivityEntryEntity
import de.apps.kilocoach.data.db.entity.ActivityTypeEntity
import de.apps.kilocoach.data.db.entity.DayRecordEntity
import de.apps.kilocoach.data.db.entity.DishEntity
import de.apps.kilocoach.data.db.entity.DrinkTypeEntity
import de.apps.kilocoach.data.db.entity.IntakeEntryEntity
import de.apps.kilocoach.data.db.entity.ProfileEntity
import de.apps.kilocoach.data.db.entity.SettingsPeriodEntity
import de.apps.kilocoach.data.db.entity.WeightEntity

@Database(
    entities = [
        ProfileEntity::class,
        WeightEntity::class,
        IntakeEntryEntity::class,
        DishEntity::class,
        DrinkTypeEntity::class,
        ActivityTypeEntity::class,
        ActivityEntryEntity::class,
        DayRecordEntity::class,
        SettingsPeriodEntity::class,
    ],
    version = 11,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class KilocoachDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun weightDao(): WeightDao
    abstract fun intakeDao(): IntakeDao
    abstract fun dishDao(): DishDao
    abstract fun drinkTypeDao(): DrinkTypeDao
    abstract fun activityTypeDao(): ActivityTypeDao
    abstract fun activityEntryDao(): ActivityEntryDao
    abstract fun dayRecordDao(): DayRecordDao
    abstract fun settingsPeriodDao(): SettingsPeriodDao

    companion object {
        const val FILE_NAME = "kilocoach.db"

        /** Version 2 (D-78): Schnellmengen je Getränketyp; bestehende Zeilen bekommen 0,2 / 0,33 / 0,5 l. Keine Daten gehen verloren. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `drink_type` ADD COLUMN `amountsMl` TEXT NOT NULL DEFAULT '200,330,500'")
            }
        }

        /** Version 3 (D-90): Bestandteile eines Foto-Eintrags als JSON; bestehende Zeilen bekommen `NULL`. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `intake_entry` ADD COLUMN `composition` TEXT")
            }
        }

        /**
         * Version 4 (D-96): Spalte `steps` für Schritte-Einträge. Bestehende Schritte-Einträge (Health Connect, `steps-…`) werden gelöscht,
         * der nächste Sync legt sie mit Schritten neu an; manuelle Einträge bleiben unverändert.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `activity_entry` ADD COLUMN `steps` INTEGER")
                db.execSQL("DELETE FROM `activity_entry` WHERE `source` = 'HEALTH_CONNECT' AND `externalId` LIKE 'steps-%'")
            }
        }

        /**
         * Version 5 (D-99): Schritte kommen nur noch von Google Fit. Die alten Schritte-Einträge (gemischte Quellen) werden gelöscht,
         * der nächste Sync legt sie neu an. Das Schema bleibt unverändert.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM `activity_entry` WHERE `source` = 'HEALTH_CONNECT' AND `externalId` LIKE 'steps-%'")
            }
        }

        /** Version 6 (D-101): Klickzähler je Getränkemenge als Text "ml:Anzahl,..."; bestehende Zeilen bekommen `NULL` (kein Zähler). */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `intake_entry` ADD COLUMN `drinkTaps` TEXT")
            }
        }

        /** Version 7 (D-104): optionale Bestandteile eines Gerichts als JSON; bestehende Zeilen bekommen `NULL` (einfaches Gericht). */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `dish` ADD COLUMN `composition` TEXT")
            }
        }

        /** Version 8 (D-110): Favorit je Getränketyp; bestehende Zeilen bekommen 0 (kein Favorit). */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `drink_type` ADD COLUMN `favorite` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Version 9 (D-113): Herkunft und Favorit je Gericht; Gerichte mit Bestandteilen gelten als PHOTO, die übrigen als MANUAL, niemand ist Favorit. */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `dish` ADD COLUMN `origin` TEXT NOT NULL DEFAULT 'MANUAL'")
                db.execSQL("ALTER TABLE `dish` ADD COLUMN `favorite` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `dish` SET `origin` = 'PHOTO' WHERE `composition` IS NOT NULL")
            }
        }

        /**
         * Version 10 (D-113): Aktivitäten rechnen nur noch mit MET. Hallensport (Seed-UUID ...0004) wird ohne Einträge gelöscht, sonst MET ohne Wert (gesperrt);
         * alle übrigen Typen mit kind != MET werden MET; der Radfahren-Seed heißt künftig „Radfahren 20 km/h“, falls der Name noch „Radfahren“ ist.
         * Die Spalten kind/defaultKm/avgSpeedKmh/kcalPerHour bleiben ungelesen in der Tabelle.
         */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "DELETE FROM `activity_type` WHERE `id` = '$GYM_SEED_ID' AND `kind` = 'KCAL_PER_HOUR' " +
                        "AND NOT EXISTS (SELECT 1 FROM `activity_entry` WHERE `activity_entry`.`typeId` = `activity_type`.`id`)",
                )
                db.execSQL("UPDATE `activity_type` SET `met` = NULL WHERE `kind` = 'KCAL_PER_HOUR'")
                db.execSQL("UPDATE `activity_type` SET `kind` = 'MET' WHERE `kind` != 'MET'")
                db.execSQL("UPDATE `activity_type` SET `name` = 'Radfahren 20 km/h' WHERE `id` = '$CYCLING_SEED_ID' AND `name` = 'Radfahren'")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `activity_entry` ADD COLUMN `garminActiveKcal` REAL")
                db.execSQL("ALTER TABLE `activity_entry` ADD COLUMN `garminSessionSteps` INTEGER")
            }
        }

        private const val GYM_SEED_ID = "6f1a0c1e-0004-4a14-9b00-000000000004"
        private const val CYCLING_SEED_ID = "6f1a0c1e-0003-4a14-9b00-000000000003"

        /** Baut die Datenbank; [seeders] laufen genau einmal beim Anlegen der Datei. [name] `null` ergibt eine In-Memory-DB. */
        fun build(
            context: Context,
            seeders: List<DatabaseSeeder> = emptyList(),
            name: String? = FILE_NAME,
        ): KilocoachDatabase =
            Room.databaseBuilder(context.applicationContext, KilocoachDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                .addCallback(SeedCallback(seeders))
                .build()
    }
}
