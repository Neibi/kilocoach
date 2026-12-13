// Diese Datei testet die Import-Modi Zusammenführen (D-11, D-42) und Ersetzen von JsonBackupService zeile für Zeile.
// Je Fall gibt es ein lokales "Gerät" (BackupEnv) und eine Importdatei aus einer zweiten Umgebung; geprüft werden Datenbestand und Zähler.
// Getestet werden MergeEngine.kt und JsonBackupService.kt; Gleichstand bei updatedAt gewinnt immer lokal.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.at
import de.apps.kilocoach.data.date
import de.apps.kilocoach.data.mapper.toDomain
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.repository.BackupDataType
import de.apps.kilocoach.domain.repository.BackupWarning
import de.apps.kilocoach.domain.repository.BackupWarningCode
import de.apps.kilocoach.domain.repository.ImportMode
import de.apps.kilocoach.domain.repository.TypeResult
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class MergeTest {
    private lateinit var env: BackupEnv

    @Before fun setUp() {
        env = BackupEnv()
    }

    @After fun tearDown() = env.close()

    private val older = "06-01T00:00:00"
    private val newer = "06-02T00:00:00"

    private suspend fun merge(file: String) = env.import(file, ImportMode.MERGE)
    private suspend fun dishes() = env.db.dishDao().getAll().map { it.toDomain() }.sortedBy { it.id }

    // --- gleiche id ---------------------------------------------------------------------------------------------

    @Test fun sameIdImportNewerWins() = runBlocking {
        env.put(dishOf("d1", "Lokal", older))
        val r = merge(fileFrom { put(dishOf("d1", "Import", newer, kcal = 999)) })
        assertEquals(listOf(dishOf("d1", "Import", newer, kcal = 999)), dishes())
        assertEquals(TypeResult(0, 1, 0), r.perType.getValue(BackupDataType.DISHES))
    }

    @Test fun sameIdImportOlderKeepsLocal() = runBlocking {
        env.put(dishOf("d1", "Lokal", newer))
        val r = merge(fileFrom { put(dishOf("d1", "Import", older)) })
        assertEquals(listOf(dishOf("d1", "Lokal", newer)), dishes())
        assertEquals(TypeResult(0, 0, 1), r.perType.getValue(BackupDataType.DISHES))
    }

    @Test fun sameIdEqualUpdatedAtKeepsLocal() = runBlocking {
        env.put(dishOf("d1", "Lokal", older, kcal = 100))
        merge(fileFrom { put(dishOf("d1", "Import", older, kcal = 200)) })
        assertEquals(listOf(dishOf("d1", "Lokal", older, kcal = 100)), dishes())
    }

    @Test fun updatedAtIsComparedInMilliseconds() = runBlocking {
        env.put(dishOf("d1", "Lokal", older))
        val file = editRecords(fileFrom { put(dishOf("d1", "Import", older)) }, "dishes") {
            it["updatedAt"] = JsonPrimitive("2025-06-01T00:00:00.000400Z")
        }
        merge(file)
        assertEquals("Lokal", dishes().single().name)
    }

    @Test fun otherTypesFollowTheSameIdRule() = runBlocking {
        env.put(intakeOf("i1", "06-01", updated = older), WeightMeasurement("w1", at(older), date("06-01"), at(older), 80.0))
        val file = fileFrom {
            put(intakeOf("i1", "06-05", updated = newer), WeightMeasurement("w1", at(newer), date("06-01"), at(newer), 79.0))
        }
        val r = merge(file)
        assertEquals(date("06-05"), env.db.intakeDao().getAll().single().logicalDate)
        assertEquals(79.0, env.db.weightDao().getAll().single().kg)
        assertEquals(TypeResult(0, 1, 0), r.perType.getValue(BackupDataType.INTAKE))
        assertEquals(TypeResult(0, 1, 0), r.perType.getValue(BackupDataType.WEIGHTS))
    }

    // --- fehlend / unbekannt ------------------------------------------------------------------------------------

    @Test fun localOnlyStaysAndUnknownImportIdIsAdded() = runBlocking {
        env.put(dishOf("d1", "Nur lokal", older), dishOf("d2", "Beide", older))
        val r = merge(fileFrom { put(dishOf("d2", "Beide", older), dishOf("d3", "Nur Import", older)) })
        assertEquals(listOf("d1", "d2", "d3"), dishes().map { it.id })
        assertEquals(TypeResult(1, 0, 1), r.perType.getValue(BackupDataType.DISHES))
    }

    // --- Namensabgleich -----------------------------------------------------------------------------------------

    @Test fun nameMatchKeepsOneDishWithLocalIdAndRewritesIntake() = runBlocking {
        env.put(dishOf("local", "pizza", older, kcal = 100))
        val file = fileFrom {
            put(dishOf("remote", "  Pizza ", newer, kcal = 200), intakeOf("i1", "06-01", dishId = "remote"))
        }
        val r = merge(file)
        val dish = dishes().single()
        assertEquals("local", dish.id)
        assertEquals("Pizza", dish.name.trim())
        assertEquals(200, dish.kcal) // Import ist neuer
        assertEquals("local", env.db.intakeDao().getAll().single().dishId)
        assertEquals(TypeResult(0, 1, 0), r.perType.getValue(BackupDataType.DISHES))
        assertTrue(r.warnings.isEmpty())
    }

    @Test fun nameMatchWithOlderImportKeepsLocalContentButStillRewritesIds() = runBlocking {
        env.put(dishOf("local", "pizza", newer, kcal = 100))
        val file = fileFrom { put(dishOf("remote", "PIZZA", older, kcal = 200), intakeOf("i1", "06-01", dishId = "remote")) }
        merge(file)
        assertEquals(listOf(dishOf("local", "pizza", newer, kcal = 100)), dishes())
        assertEquals("local", env.db.intakeDao().getAll().single().dishId)
    }

    @Test fun nameMatchWithEqualUpdatedAtKeepsLocalContent() = runBlocking {
        env.put(dishOf("local", "pizza", older, kcal = 100))
        merge(fileFrom { put(dishOf("remote", "Pizza", older, kcal = 200)) })
        assertEquals(listOf(dishOf("local", "pizza", older, kcal = 100)), dishes())
    }

    @Test fun idMatchHasPriorityOverNameMatch() = runBlocking {
        env.put(dishOf("A", "Alpha", older), dishOf("B", "Beta", older))
        merge(fileFrom { put(dishOf("A", "Beta", newer)) })
        val byId = dishes().associateBy { it.id }
        assertEquals("Beta", byId.getValue("A").name)
        assertEquals("Beta", byId.getValue("B").name)
        assertEquals(newer.let { at(it) }, byId.getValue("A").updatedAt)
        assertEquals(at(older), byId.getValue("B").updatedAt)
    }

    @Test fun drinkTypesAndActivityTypesAreMatchedByNameToo() = runBlocking {
        env.put(drinkOf("dt-l", "cola", older), typeOf("t-l", "radfahren", older))
        val file = fileFrom {
            put(
                drinkOf("dt-r", "Cola", newer, kcal = 450), typeOf("t-r", "Radfahren", newer, met = 7.5),
                intakeOf("i1", "06-01", drinkTypeId = "dt-r"), activityOf("a1", "06-01", "t-r"),
            )
        }
        val r = merge(file)
        val drink = env.db.drinkTypeDao().getAll().single()
        assertEquals("dt-l", drink.id)
        assertEquals(450, drink.kcalPerLiter)
        val type = env.db.activityTypeDao().getAll().single()
        assertEquals("t-l", type.id)
        assertEquals(7.5, type.met)
        assertEquals("dt-l", env.db.intakeDao().getAll().single().drinkTypeId)
        assertEquals("t-l", env.db.activityEntryDao().getAll().single().typeId)
        assertTrue(r.warnings.isEmpty())
    }

    // --- verwaiste Verweise -------------------------------------------------------------------------------------

    @Test fun referencesToLocalOnlyRecordsAreFineOthersAreOrphans() = runBlocking {
        env.put(dishOf("local-only", "Nur lokal", older), typeOf("t-local", "Lokal", older))
        val file = fileFrom {
            put(
                intakeOf("i1", "06-01", dishId = "local-only"), intakeOf("i2", "06-01", dishId = "nirgends"),
                activityOf("a1", "06-01", "t-local"), activityOf("a2", "06-01", "t-nirgends"),
            )
        }
        val r = merge(file)
        val intake = env.db.intakeDao().getAll().associateBy { it.id }
        assertEquals("local-only", intake.getValue("i1").dishId)
        assertNull(intake.getValue("i2").dishId)
        assertEquals("t-nirgends", env.db.activityEntryDao().getAll().first { it.id == "a2" }.typeId)
        assertEquals(
            setOf(
                BackupWarning(BackupWarningCode.ORPHAN_DISH_ID, "i2"),
                BackupWarning(BackupWarningCode.ORPHAN_ACTIVITY_TYPE_ID, "a2"),
            ),
            r.warnings.toSet(),
        )
    }

    // --- DayRecord, Perioden ------------------------------------------------------------------------------------

    @Test fun dayRecordIsMatchedByDateAndNewerWinsCompletely() = runBlocking {
        env.put(dayOf("r-local", "06-01", older, closed = false), dayOf("r-keep", "06-02", newer))
        val r = merge(fileFrom { put(dayOf("r-remote", "06-01", newer, closed = true)) })
        val days = env.db.dayRecordDao().getAll().map { it.toDomain() }.associateBy { it.logicalDate }
        assertEquals(2, days.size)
        assertEquals(dayOf("r-remote", "06-01", newer, closed = true), days.getValue(date("06-01")))
        assertEquals("r-keep", days.getValue(date("06-02")).id)
        assertEquals(TypeResult(0, 1, 0), r.perType.getValue(BackupDataType.DAY_RECORDS))
    }

    @Test fun dayRecordOlderImportAndTieKeepLocal() = runBlocking {
        env.put(dayOf("r-local", "06-01", newer, closed = false))
        merge(fileFrom { put(dayOf("r-remote", "06-01", older, closed = true)) })
        merge(fileFrom { put(dayOf("r-remote2", "06-01", newer, closed = true)) })
        assertEquals(dayOf("r-local", "06-01", newer, closed = false), env.db.dayRecordDao().getAll().single().toDomain())
    }

    @Test fun periodsAreMergedPerValidFrom() = runBlocking {
        env.put(periodOf("s1", "06-01", older, factor = 1.2), periodOf("s2", "07-01", older))
        val file = fileFrom {
            put(periodOf("s1-remote", "06-01", newer, factor = 1.5), periodOf("s3", "08-01", older), periodOf("s2-remote", "07-01", older, factor = 1.6))
        }
        val r = merge(file)
        val periods = env.db.settingsPeriodDao().getAll().map { it.toDomain() }.associateBy { it.validFrom }
        assertEquals(3, periods.size)
        assertEquals(periodOf("s1-remote", "06-01", newer, factor = 1.5), periods.getValue(date("06-01")))
        assertEquals("s2", periods.getValue(date("07-01")).id) // Gleichstand: lokal
        assertEquals("s3", periods.getValue(date("08-01")).id)
        assertEquals(TypeResult(1, 1, 1), r.perType.getValue(BackupDataType.SETTINGS_PERIODS))
    }

    // --- Settings, Profil ---------------------------------------------------------------------------------------

    @Test fun startDateIsTheEarlierOfBoth() = runBlocking {
        env.put(settingsOf(older, "06-05", threshold = 1.0))
        merge(fileFrom { put(settingsOf(newer, "06-01", threshold = 2.0)) })
        val s = env.appSettings()
        assertEquals(date("06-01"), s.startDate)
        assertEquals(2.0, s.divergenceThresholdKg) // neuer
        assertEquals(at(newer), s.updatedAt)
    }

    @Test fun startDateStaysEarlierLocalEvenWhenImportIsNewer() = runBlocking {
        env.put(settingsOf(older, "06-01", threshold = 1.0))
        merge(fileFrom { put(settingsOf(newer, "06-05", threshold = 2.0)) })
        val s = env.appSettings()
        assertEquals(date("06-01"), s.startDate)
        assertEquals(2.0, s.divergenceThresholdKg)
    }

    @Test fun olderImportSettingsKeepLocalButTakeEarlierStartDate() = runBlocking {
        env.put(settingsOf(newer, "06-05", threshold = 1.0))
        val r = merge(fileFrom { put(settingsOf(older, "06-01", threshold = 2.0)) })
        val s = env.appSettings()
        assertEquals(1.0, s.divergenceThresholdKg)
        assertEquals(date("06-01"), s.startDate)
        assertEquals(TypeResult(0, 1, 0), r.perType.getValue(BackupDataType.SETTINGS))
    }

    @Test fun nullStartDateDoesNotCount() = runBlocking {
        env.put(settingsOf(older, "06-05"))
        merge(fileFrom { put(settingsOf(newer, null, threshold = 2.0)) })
        assertEquals(date("06-05"), env.appSettings().startDate)
        assertEquals(2.0, env.appSettings().divergenceThresholdKg)
    }

    @Test fun profileNewerWinsRegardlessOfId() = runBlocking {
        env.put(Profile("p-local", at(older), 170, 1980, Sex.MALE, date("06-01")))
        merge(fileFrom { put(Profile("p-remote", at(newer), 181, 1991, Sex.FEMALE, date("06-02"))) })
        val p = env.db.profileDao().getAll().single().toDomain()
        assertEquals("p-remote", p.id)
        assertEquals(181, p.heightCm)
    }

    @Test fun profileOlderOrEqualKeepsLocalAndMissingLocalIsAdded() = runBlocking {
        env.put(Profile("p-local", at(newer), 170, 1980, Sex.MALE, date("06-01")))
        merge(fileFrom { put(Profile("p-remote", at(older), 181, 1991, Sex.FEMALE, date("06-02"))) })
        merge(fileFrom { put(Profile("p-tie", at(newer), 150, 1950, Sex.FEMALE, date("06-02"))) })
        assertEquals("p-local", env.db.profileDao().getAll().single().id)

        val fresh = BackupEnv()
        try {
            val r = fresh.import(fileFrom { put(Profile("p-remote", at(older), 181, 1991, Sex.FEMALE, date("06-02"))) }, ImportMode.MERGE)
            assertEquals("p-remote", fresh.db.profileDao().getAll().single().id)
            assertEquals(TypeResult(1, 0, 0), r.perType.getValue(BackupDataType.PROFILE))
        } finally {
            fresh.close()
        }
    }

    @Test fun importWithoutProfileKeepsLocalProfile() = runBlocking {
        env.put(Profile("p-local", at(older), 170, 1980, Sex.MALE, date("06-01")))
        merge(fileFrom { })
        assertEquals("p-local", env.db.profileDao().getAll().single().id)
    }

    @Test fun mergingTheSameFileTwiceChangesNothing() = runBlocking {
        val file = fileFrom { seedFull() }
        merge(file)
        val before = env.export()
        val r = merge(file)
        assertEquals(before, env.export())
        r.perType.filterKeys { it != BackupDataType.PROFILE }.forEach { (type, res) ->
            assertEquals(0, res.added, "$type")
            assertEquals(0, res.updated, "$type")
        }
    }

    // --- Ersetzen -----------------------------------------------------------------------------------------------

    @Test fun replaceKeepsOnlyImportData() = runBlocking {
        env.seedFull()
        env.put(dishOf("seed", "Seed-Gericht", older), drinkOf("seed-drink", "Wasser", older), typeOf("seed-type", "Gehen", older))
        val file = fileFrom { put(dishOf("x", "Nur Import", newer), settingsOf(newer, "06-10", threshold = 2.0)) }
        val r = env.import(file, ImportMode.REPLACE)
        assertEquals(listOf("x"), dishes().map { it.id })
        assertTrue(env.db.weightDao().getAll().isEmpty())
        assertTrue(env.db.intakeDao().getAll().isEmpty())
        assertTrue(env.db.drinkTypeDao().getAll().isEmpty())
        assertTrue(env.db.activityTypeDao().getAll().isEmpty())
        assertTrue(env.db.activityEntryDao().getAll().isEmpty())
        assertTrue(env.db.dayRecordDao().getAll().isEmpty())
        assertTrue(env.db.settingsPeriodDao().getAll().isEmpty())
        assertTrue(env.db.profileDao().getAll().isEmpty())
        // Einstellungen kommen komplett aus der Datei, auch ein späteres startDate.
        assertEquals(date("06-10"), env.appSettings().startDate)
        assertEquals(2.0, env.appSettings().divergenceThresholdKg)
        assertEquals(TypeResult(1, 0, 0), r.perType.getValue(BackupDataType.DISHES))
    }
}
