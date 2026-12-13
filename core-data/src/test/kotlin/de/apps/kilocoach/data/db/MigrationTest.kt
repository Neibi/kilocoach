// Diese Testdatei prüft die Room-Migration 1 -> 2 (D-78): Eine Datenbank im Zustand von Version 1 (Tabelle drink_type ohne Spalte amountsMl)
// bekommt die Spalte mit dem Standard 200,330,500, vorhandene Zeilen bleiben unverändert erhalten. Getestet wird KilocoachDatabase.MIGRATION_1_2.
// Zusätzlich Migration 2 -> 3 (D-90): intake_entry bekommt die Spalte composition (NULL), Zeilen bleiben erhalten (MIGRATION_2_3).
// Migration 3 -> 4 (D-96): activity_entry bekommt die Spalte steps; Schritte-Einträge werden gelöscht, manuelle bleiben (MIGRATION_3_4); Migration 4 -> 5 (D-99) löscht die Schritte-Einträge erneut (MIGRATION_4_5); Migration 5 -> 6 (D-101) fügt intake_entry.drinkTaps (NULL) hinzu (MIGRATION_5_6); Migration 6 -> 7 (D-104) fügt dish.composition (NULL) hinzu (MIGRATION_6_7); Migration 7 -> 8 (D-110) fügt drink_type.favorite (0) hinzu (MIGRATION_7_8); Migration 8 -> 9 (D-113) fügt dish.origin und dish.favorite hinzu, Gerichte mit Bestandteilen werden PHOTO (MIGRATION_8_9); Migration 9 -> 10 (D-113) macht alle Aktivitätstypen zu MET, Hallensport wird ohne Einträge gelöscht, der Radfahren-Seed umbenannt (MIGRATION_9_10).
package de.apps.kilocoach.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @Test
    fun migrationAddsAmountsColumnWithDefaultAndKeepsRows() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `drink_type` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `name` TEXT NOT NULL, `kcalPerLiter` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                    db.execSQL("INSERT INTO drink_type VALUES ('a', 1000, 'Sonstiges', 400), ('b', 2000, 'Cola', 420)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build(),
        )
        val db = helper.writableDatabase
        KilocoachDatabase.MIGRATION_1_2.migrate(db)
        db.query("SELECT id, name, kcalPerLiter, amountsMl FROM drink_type ORDER BY id").use { c ->
            assertEquals(2, c.count)
            c.moveToFirst()
            assertEquals(listOf("a", "Sonstiges", "400", "200,330,500"), (0..3).map { c.getString(it) })
            c.moveToNext()
            assertEquals(listOf("b", "Cola", "420", "200,330,500"), (0..3).map { c.getString(it) })
        }
        helper.close()
        context.deleteDatabase(name)
    }

    @Test
    fun migration2To3AddsNullableCompositionAndKeepsRows() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-3.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `intake_entry` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `logicalDate` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `name` TEXT NOT NULL, `kcal` INTEGER NOT NULL, `source` TEXT NOT NULL, `dishId` TEXT, `drinkTypeId` TEXT, `liters` REAL, PRIMARY KEY(`id`))")
                    db.execSQL("INSERT INTO intake_entry VALUES ('a', 1000, '2025-06-01', 2000, 'Pasta', 600, 'PHOTO_AI', NULL, NULL, NULL)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build(),
        )
        val db = helper.writableDatabase
        KilocoachDatabase.MIGRATION_2_3.migrate(db)
        db.query("SELECT id, name, kcal, composition FROM intake_entry").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals(listOf("a", "Pasta", "600"), (0..2).map { c.getString(it) })
            assertEquals(true, c.isNull(3))
        }
        helper.close()
        context.deleteDatabase(name)
    }

    @Test
    fun migration3To4AddsStepsAndDeletesStepsEntries() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-4.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `activity_entry` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `logicalDate` TEXT NOT NULL, `typeId` TEXT NOT NULL, `durationMin` INTEGER NOT NULL, `distanceKm` REAL, `source` TEXT NOT NULL, `sourceApp` TEXT, `externalId` TEXT, `excluded` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                    db.execSQL("INSERT INTO activity_entry VALUES ('m', 1000, '2025-06-01', 't', 30, NULL, 'MANUAL', NULL, NULL, 0)")
                    db.execSQL("INSERT INTO activity_entry VALUES ('s', 1000, '2025-06-01', 't', 40, NULL, 'HEALTH_CONNECT', NULL, 'steps-2025-06-01', 1)")
                    db.execSQL("INSERT INTO activity_entry VALUES ('h', 1000, '2025-06-01', 't', 20, NULL, 'HEALTH_CONNECT', 'app', 'session-1', 0)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build(),
        )
        val db = helper.writableDatabase
        KilocoachDatabase.MIGRATION_3_4.migrate(db)
        db.query("SELECT id, durationMin, steps FROM activity_entry ORDER BY id").use { c ->
            assertEquals(2, c.count)
            c.moveToFirst()
            assertEquals(listOf("h", "20"), (0..1).map { c.getString(it) })
            assertEquals(true, c.isNull(2))
            c.moveToNext()
            assertEquals(listOf("m", "30"), (0..1).map { c.getString(it) })
            assertEquals(true, c.isNull(2))
        }
        helper.close()
        context.deleteDatabase(name)
    }

    @Test
    fun migration4To5DeletesOnlyStepsEntries() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-5.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `activity_entry` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `logicalDate` TEXT NOT NULL, `typeId` TEXT NOT NULL, `durationMin` INTEGER NOT NULL, `distanceKm` REAL, `source` TEXT NOT NULL, `sourceApp` TEXT, `externalId` TEXT, `excluded` INTEGER NOT NULL, `steps` INTEGER, PRIMARY KEY(`id`))")
                    db.execSQL("INSERT INTO activity_entry VALUES ('m', 1000, '2025-06-01', 't', 30, NULL, 'MANUAL', NULL, NULL, 0, NULL)")
                    db.execSQL("INSERT INTO activity_entry VALUES ('s', 1000, '2025-06-01', 't', 40, NULL, 'HEALTH_CONNECT', NULL, 'steps-2025-06-01', 0, 7000)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build(),
        )
        val db = helper.writableDatabase
        KilocoachDatabase.MIGRATION_4_5.migrate(db)
        db.query("SELECT id FROM activity_entry").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("m", c.getString(0))
        }
        helper.close()
        context.deleteDatabase(name)
    }

    @Test
    fun migration5To6AddsNullableDrinkTapsAndKeepsRows() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-6.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `intake_entry` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `logicalDate` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `name` TEXT NOT NULL, `kcal` INTEGER NOT NULL, `source` TEXT NOT NULL, `dishId` TEXT, `drinkTypeId` TEXT, `liters` REAL, `composition` TEXT, PRIMARY KEY(`id`))")
                    db.execSQL("INSERT INTO intake_entry VALUES ('a', 1000, '2025-06-01', 2000, 'Cola', 210, 'DRINK', NULL, 'dt', 0.5, NULL)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build(),
        )
        val db = helper.writableDatabase
        KilocoachDatabase.MIGRATION_5_6.migrate(db)
        db.query("SELECT id, kcal, drinkTaps FROM intake_entry").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("a", c.getString(0))
            assertEquals(210, c.getInt(1))
            assertEquals(true, c.isNull(2))
        }
        helper.close()
        context.deleteDatabase(name)
    }

    @Test
    fun migration6To7AddsNullableDishCompositionAndKeepsRows() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-7.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `dish` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `name` TEXT NOT NULL, `kcal` INTEGER NOT NULL, `lastUsedAt` INTEGER, PRIMARY KEY(`id`))")
                    db.execSQL("INSERT INTO dish VALUES ('d', 1000, 'Pasta', 600, NULL)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build(),
        )
        val db = helper.writableDatabase
        KilocoachDatabase.MIGRATION_6_7.migrate(db)
        db.query("SELECT id, kcal, composition FROM dish").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("d", c.getString(0))
            assertEquals(600, c.getInt(1))
            assertEquals(true, c.isNull(2))
        }
        helper.close()
        context.deleteDatabase(name)
    }

    @Test
    fun migration7To8AddsFavoriteDefaultFalseAndKeepsRows() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-8.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `drink_type` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `name` TEXT NOT NULL, `kcalPerLiter` INTEGER NOT NULL, `amountsMl` TEXT NOT NULL DEFAULT '200,330,500', PRIMARY KEY(`id`))")
                    db.execSQL("INSERT INTO drink_type VALUES ('a', 1000, 'Cola', 420, '330,500')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build(),
        )
        val db = helper.writableDatabase
        KilocoachDatabase.MIGRATION_7_8.migrate(db)
        db.query("SELECT id, name, favorite FROM drink_type").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("a", c.getString(0))
            assertEquals("Cola", c.getString(1))
            assertEquals(0, c.getInt(2))
        }
        helper.close()
        context.deleteDatabase(name)
    }

    @Test
    fun migration8To9AddsOriginAndFavoriteAndMarksCompositionDishesAsPhoto() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-9.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `dish` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `name` TEXT NOT NULL, `kcal` INTEGER NOT NULL, `lastUsedAt` INTEGER, `composition` TEXT, PRIMARY KEY(`id`))")
                    db.execSQL("INSERT INTO dish VALUES ('simple', 1000, 'Suppe', 150, NULL, NULL)")
                    db.execSQL("INSERT INTO dish VALUES ('photo', 1000, 'Pasta', 600, 5, '{}')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build(),
        )
        val db = helper.writableDatabase
        KilocoachDatabase.MIGRATION_8_9.migrate(db)
        db.query("SELECT id, kcal, origin, favorite FROM dish ORDER BY id").use { c ->
            assertEquals(2, c.count)
            c.moveToFirst()
            assertEquals("photo", c.getString(0))
            assertEquals(600, c.getInt(1))
            assertEquals("PHOTO", c.getString(2))
            assertEquals(0, c.getInt(3))
            c.moveToNext()
            assertEquals("simple", c.getString(0))
            assertEquals("MANUAL", c.getString(2))
            assertEquals(0, c.getInt(3))
        }
        helper.close()
        context.deleteDatabase(name)
    }

    private val gymId = "6f1a0c1e-0004-4a14-9b00-000000000004"
    private val bikeId = "6f1a0c1e-0003-4a14-9b00-000000000003"

    /** Baut eine v9-Datenbank mit [typeRows] (activity_type) und [entryTypeIds] (je ein activity_entry), führt MIGRATION_9_10 aus und gibt `id -> (name, kind, met)` zurück. */
    private fun migrate9To10(typeRows: List<String>, entryTypeIds: List<String>): Map<String, Triple<String, String, Double?>> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-10.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `activity_type` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `met` REAL, `defaultKm` REAL, `avgSpeedKmh` REAL, `kcalPerHour` INTEGER, `hcExerciseType` INTEGER, PRIMARY KEY(`id`))")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `activity_entry` (`id` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `logicalDate` TEXT NOT NULL, `typeId` TEXT NOT NULL, `durationMin` INTEGER NOT NULL, `distanceKm` REAL, `source` TEXT NOT NULL, `sourceApp` TEXT, `externalId` TEXT, `excluded` INTEGER NOT NULL, `steps` INTEGER, PRIMARY KEY(`id`))")
                    typeRows.forEach { db.execSQL("INSERT INTO activity_type VALUES $it") }
                    entryTypeIds.forEachIndexed { i, t ->
                        db.execSQL("INSERT INTO activity_entry VALUES ('e$i', 1000, '2025-06-01', '$t', 30, NULL, 'MANUAL', NULL, NULL, 0, NULL)")
                    }
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build(),
        )
        val db = helper.writableDatabase
        KilocoachDatabase.MIGRATION_9_10.migrate(db)
        val result = db.query("SELECT id, name, kind, met FROM activity_type").use { c ->
            buildMap {
                while (c.moveToNext()) put(c.getString(0), Triple(c.getString(1), c.getString(2), if (c.isNull(3)) null else c.getDouble(3)))
            }
        }
        helper.close()
        context.deleteDatabase(name)
        return result
    }

    private fun gymRow() = "('$gymId', 0, 'Hallensport', 'KCAL_PER_HOUR', NULL, NULL, NULL, 500, NULL)"
    private fun bikeRow(name: String) = "('$bikeId', 0, '$name', 'CYCLING', 8.0, 12.0, 20.0, NULL, NULL)"

    @Test
    fun migration9To10DeletesGymWithoutEntries() {
        val r = migrate9To10(listOf(gymRow(), bikeRow("Radfahren")), emptyList())
        assertEquals(setOf(bikeId), r.keys)
    }

    @Test
    fun migration9To10KeepsGymWithEntriesAsBlockedMet() {
        val r = migrate9To10(listOf(gymRow()), listOf(gymId))
        assertEquals(Triple("Hallensport", "MET", null), r.getValue(gymId))
    }

    @Test
    fun migration9To10MakesOtherNonMetTypesMetAndKeepsMet() {
        val r = migrate9To10(
            listOf("('x', 0, 'Yoga', 'KCAL_PER_HOUR', NULL, NULL, NULL, 200, NULL)", "('y', 0, 'Spinning', 'CYCLING', 9.0, 10.0, 25.0, NULL, NULL)"),
            emptyList(),
        )
        assertEquals(Triple("Yoga", "MET", null), r.getValue("x"))
        assertEquals(Triple("Spinning", "MET", 9.0), r.getValue("y"))
    }

    @Test
    fun migration9To10RenamesCyclingSeedOnlyIfStillNamedRadfahren() {
        assertEquals(Triple("Radfahren 20 km/h", "MET", 8.0), migrate9To10(listOf(bikeRow("Radfahren")), emptyList()).getValue(bikeId))
        assertEquals("Mountainbike", migrate9To10(listOf(bikeRow("Mountainbike")), emptyList()).getValue(bikeId).first)
        assertEquals("Radfahren 20 km/h", migrate9To10(listOf(bikeRow("Radfahren 20 km/h")), emptyList()).getValue(bikeId).first)
    }
}
