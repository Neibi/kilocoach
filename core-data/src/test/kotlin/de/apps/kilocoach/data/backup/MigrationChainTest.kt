// Diese Datei testet die Migrationskette für ältere Sicherungsdateien mit einem Test-Migrator v0 -> v1 (Feld meals statt intake).
// Sie prüft Vorschau (needsMigration), Import über die Kette, fehlende Glieder, fehlschlagende Migratoren und die Ablehnung von Version 2.
// Getestet werden MigrationChain.kt, BackupValidator.kt und JsonBackupService.kt.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.domain.repository.BackupDataType
import de.apps.kilocoach.domain.repository.BackupErrorCode
import de.apps.kilocoach.domain.repository.ImportMode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class MigrationChainTest {
    private lateinit var env: BackupEnv

    @Before fun setUp() {
        env = BackupEnv()
    }

    @After fun tearDown() = env.close()

    /** Alte Dateien nannten die Zufuhr `meals`. */
    private val mealsToIntake = object : BackupMigrator {
        override val fromVersion = 0
        override fun migrate(root: JsonObject): JsonObject {
            val data = root.getValue("data") as JsonObject
            val migrated = JsonObject(data.filterKeys { it != "meals" } + ("intake" to data.getValue("meals")))
            return JsonObject(root + ("data" to migrated))
        }
    }
    private val chain = MigrationChain(listOf(mealsToIntake))

    private suspend fun legacyFile(): String {
        val current = fileFrom { seedFull() }
        return editRoot(editData(current) { it["meals"] = it.remove("intake")!! }) { it["schemaVersion"] = JsonPrimitive(0) }
    }

    @Test fun legacyFileIsRejectedWithoutMigrator() = runBlocking {
        val p = env.preview(legacyFile())
        assertTrue(p.errors.any { it.code == BackupErrorCode.UNKNOWN_VERSION })
    }

    @Test fun previewMigratesAndReportsNeedsMigration() = runBlocking {
        val p = env.preview(legacyFile(), chain)
        assertTrue(p.errors.isEmpty(), "${p.errors}")
        assertTrue(p.needsMigration)
        assertEquals(0, p.schemaVersion)
        assertEquals(4, p.counts.getValue(BackupDataType.INTAKE))
    }

    @Test fun importAppliesChainAndExportIsCurrentVersion() = runBlocking {
        env.import(legacyFile(), ImportMode.REPLACE, chain)
        assertEquals(4, env.db.intakeDao().getAll().size)
        assertTrue(env.export().contains("\"schemaVersion\": 1"))
    }

    @Test fun currentFileDoesNotNeedMigration() = runBlocking {
        assertEquals(false, env.preview(fileFrom { seedFull() }, chain).needsMigration)
    }

    @Test fun versionTwoIsRejectedEvenWithMigrators() = runBlocking {
        val file = editRoot(fileFrom { seedFull() }) { it["schemaVersion"] = JsonPrimitive(2) }
        val p = env.preview(file, chain)
        assertTrue(p.errors.any { it.code == BackupErrorCode.NEWER_VERSION })
        assertEquals(false, p.needsMigration)
    }

    @Test fun failingMigratorIsReportedNotThrown() = runBlocking {
        val broken = MigrationChain(listOf(object : BackupMigrator {
            override val fromVersion = 0
            override fun migrate(root: JsonObject): JsonObject = error("kaputt")
        }))
        val p = env.preview(legacyFile(), broken)
        assertTrue(p.errors.any { it.code == BackupErrorCode.MIGRATION_FAILED })
    }

    @Test fun chainSetsSchemaVersionAndReportsMissingLinks() {
        val root = JsonObject(mapOf("schemaVersion" to JsonPrimitive(0), "data" to JsonObject(mapOf("meals" to JsonObject(emptyMap())))))
        val migrated = assertNotNull(chain.migrate(root, 0))
        assertEquals(CURRENT_SCHEMA_VERSION, migrated.getValue("schemaVersion").jsonPrimitive.int)
        assertNull(chain.migrate(root, -1))
        assertNull(MigrationChain().migrate(root, 0))
        assertEquals(root, MigrationChain().migrate(root, CURRENT_SCHEMA_VERSION))
    }

    @Test fun productiveChainIsEmptyAndSchemaIsOne() {
        assertEquals(1, CURRENT_SCHEMA_VERSION)
        assertNull(MigrationChain().migrate(JsonObject(emptyMap()), 0))
    }
}
