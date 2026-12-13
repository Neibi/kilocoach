// Diese Datei testet die Prüfung von Sicherungsdateien: Fehlercodes, Warnungen zu verwaisten Verweisen und das Abweisen beim Import.
// Jede ungültige Datei muss Vorschau-Fehler liefern, beim Import BackupImportException werfen, die Daten unverändert lassen und kein Backup anlegen.
// Getestet werden BackupValidator.kt, DtoMapper.kt und JsonBackupService.kt.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.domain.repository.BackupDataType
import de.apps.kilocoach.domain.repository.BackupErrorCode
import de.apps.kilocoach.domain.repository.BackupImportException
import de.apps.kilocoach.domain.repository.BackupWarningCode
import de.apps.kilocoach.domain.repository.ImportMode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class ValidationTest {
    private lateinit var env: BackupEnv
    private lateinit var valid: String

    @Before fun setUp() = runBlocking {
        env = BackupEnv()
        valid = fileFrom { seedFull() }
        env.put(dishOf("local", "Lokal", "05-01T00:00:00"))
    }

    @After fun tearDown() = env.close()

    /** Vorschau meldet [code]; Import (beide Modi) wirft, ändert nichts und legt kein Backup an. */
    private suspend fun assertRejected(json: String, code: BackupErrorCode) {
        val preview = env.preview(json)
        assertTrue(preview.errors.any { it.code == code }, "erwartet $code, war ${preview.errors}")
        val before = env.export()
        for (mode in ImportMode.entries) {
            val e = assertFailsWith<BackupImportException> { env.import(json, mode) }
            assertTrue(e.errors.any { it.code == code })
        }
        assertEquals(before, env.export())
        assertTrue(env.backupFiles().isEmpty())
    }

    @Test fun newerVersionIsRejected() = runBlocking {
        val json = editRoot(valid) { it["schemaVersion"] = JsonPrimitive(2) }
        assertRejected(json, BackupErrorCode.NEWER_VERSION)
        assertEquals(2, env.preview(json).schemaVersion)
    }

    @Test fun legacyActivityTypeFieldsAreIgnored() = runBlocking {
        val json = editRecords(valid, "activityTypes") {
            it["kind"] = JsonPrimitive("CYCLING")
            it["defaultKm"] = JsonPrimitive(12.0)
            it["avgSpeedKmh"] = JsonPrimitive(20.0)
            it["kcalPerHour"] = JsonPrimitive(500)
        }
        assertTrue(env.preview(json).errors.isEmpty())
        env.import(json, ImportMode.REPLACE)
        assertEquals(2, env.db.activityTypeDao().getAll().size)
    }

    @Test fun notJsonIsRejected() = runBlocking {
        assertRejected("das ist kein json", BackupErrorCode.NOT_JSON)
        assertRejected("", BackupErrorCode.NOT_JSON)
        assertRejected("[1, 2]", BackupErrorCode.NOT_JSON)
        assertRejected("{\"schemaVersion\": 1", BackupErrorCode.NOT_JSON)
    }

    @Test fun previewOfInvalidFileDoesNotThrowAndIsEmpty() = runBlocking {
        val p = env.preview("müll")
        assertTrue(p.errors.isNotEmpty())
        assertEquals(0, p.counts.getValue(BackupDataType.INTAKE))
        assertNull(p.exportedAt)
        assertNull(p.dateFrom)
    }

    @Test fun missingSchemaVersionIsRejected() = runBlocking {
        assertRejected(editRoot(valid) { it.remove("schemaVersion") }, BackupErrorCode.MISSING_SCHEMA_VERSION)
        assertRejected(editRoot(valid) { it["schemaVersion"] = JsonPrimitive("1") }, BackupErrorCode.MISSING_SCHEMA_VERSION)
    }

    @Test fun olderVersionWithoutMigratorIsRejected() = runBlocking {
        assertRejected(editRoot(valid) { it["schemaVersion"] = JsonPrimitive(0) }, BackupErrorCode.UNKNOWN_VERSION)
    }

    @Test fun negativeKcalIsRejected() = runBlocking {
        val json = editRecords(valid, "intake") { if (it["id"] == JsonPrimitive("i2")) it["kcal"] = JsonPrimitive(-5) }
        assertRejected(json, BackupErrorCode.NEGATIVE_KCAL)
        assertTrue(env.preview(json).errors.any { it.detail?.contains("i2") == true })
    }

    @Test fun nonPositiveKgIsRejected() = runBlocking {
        assertRejected(editRecords(valid, "weights") { it["kg"] = JsonPrimitive(0.0) }, BackupErrorCode.NON_POSITIVE_KG)
        assertRejected(editRecords(valid, "weights") { it["kg"] = JsonPrimitive(-70.0) }, BackupErrorCode.NON_POSITIVE_KG)
    }

    @Test fun duplicateIdIsRejected() = runBlocking {
        val json = editRecords(valid, "intake") { it["id"] = JsonPrimitive("i1") }
        assertRejected(json, BackupErrorCode.DUPLICATE_ID)
    }

    @Test fun duplicateDayAndPeriodKeysAreRejected() = runBlocking {
        assertRejected(editRecords(valid, "dayRecords") { it["logicalDate"] = JsonPrimitive("2025-06-01") }, BackupErrorCode.DUPLICATE_ID)
        assertRejected(editRecords(valid, "settingsPeriods") { it["validFrom"] = JsonPrimitive("2025-06-01") }, BackupErrorCode.DUPLICATE_ID)
    }

    @Test fun unknownEnumValueIsRejected() = runBlocking {
        assertRejected(editRecords(valid, "intake") { it["source"] = JsonPrimitive("TELEPATHIE") }, BackupErrorCode.UNKNOWN_ENUM_VALUE)
        assertRejected(editData(valid) { d ->
            d["profile"] = JsonObject(d.getValue("profile").jsonObject + ("sex" to JsonPrimitive("Q")))
        }, BackupErrorCode.UNKNOWN_ENUM_VALUE)
    }

    @Test fun missingRequiredFieldIsRejected() = runBlocking {
        assertRejected(editRecords(valid, "dishes") { it.remove("name") }, BackupErrorCode.MISSING_FIELD)
        assertRejected(editData(valid) { it.remove("intake") }, BackupErrorCode.MISSING_FIELD)
        assertRejected(editData(valid) { it.remove("settings") }, BackupErrorCode.MISSING_FIELD)
    }

    @Test fun malformedValuesAreRejected() = runBlocking {
        assertRejected(editRecords(valid, "weights") { it["logicalDate"] = JsonPrimitive("gestern") }, BackupErrorCode.INVALID_VALUE)
        assertRejected(editRecords(valid, "weights") { it["timestamp"] = JsonPrimitive("12:00") }, BackupErrorCode.INVALID_VALUE)
        assertRejected(editRecords(valid, "intake") { it["kcal"] = JsonPrimitive("viel") }, BackupErrorCode.INVALID_VALUE)
        assertRejected(editRecords(valid, "activities") { it["durationMin"] = JsonPrimitive(-1) }, BackupErrorCode.INVALID_VALUE)
        assertRejected(editRoot(valid) { it["exportedAt"] = JsonPrimitive("heute") }, BackupErrorCode.INVALID_VALUE)
    }

    @Test fun orphanReferencesAreToleratedWithWarnings() = runBlocking {
        val withOrphanIntake = editRecords(valid, "intake") {
            when (it["id"]) {
                JsonPrimitive("i1") -> it["dishId"] = JsonPrimitive("ghost-dish")
                JsonPrimitive("i2") -> it["drinkTypeId"] = JsonPrimitive("ghost-drink")
                else -> Unit
            }
        }
        val json = editRecords(withOrphanIntake, "activities") { it["typeId"] = JsonPrimitive("ghost-type") }

        val preview = env.preview(json)
        assertTrue(preview.errors.isEmpty())
        assertEquals(
            setOf(
                BackupWarningCode.ORPHAN_DISH_ID to "i1",
                BackupWarningCode.ORPHAN_DRINK_TYPE_ID to "i2",
                BackupWarningCode.ORPHAN_ACTIVITY_TYPE_ID to "a1",
            ),
            preview.warnings.map { it.code to it.detail }.toSet(),
        )

        val result = env.import(json, ImportMode.REPLACE)
        assertEquals(preview.warnings.toSet(), result.warnings.toSet())
        val intake = env.db.intakeDao().getAll().associateBy { it.id }
        assertNull(intake.getValue("i1").dishId)
        assertNull(intake.getValue("i2").drinkTypeId)
        // Die Aktivität behält ihren (verwaisten) Typ.
        assertEquals("ghost-type", env.db.activityEntryDao().getAll().single().typeId)
    }

    @Test fun validFileImportsWithoutWarnings() = runBlocking {
        val result = env.import(valid, ImportMode.MERGE)
        assertTrue(result.warnings.isEmpty())
    }
}
