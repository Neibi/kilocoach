// Diese Testdatei prüft das optionale Backup-Feld `drinkTaps` je Zufuhr-Eintrag (D-101): Rundreise, alte Datei ohne Feld, Bereinigung ungültiger Werte, Merge (neuere Version gewinnt).
// Getestet werden JsonBackupService, DtoMapper und DrinkTapsCodec; Hilfen stehen in BackupTestSupport.kt.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.mapper.toDomain
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.ImportMode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class DrinkTapsBackupTest {
    private lateinit var source: BackupEnv
    private lateinit var target: BackupEnv

    @Before fun setUp() {
        source = BackupEnv()
        target = BackupEnv()
    }

    @After fun tearDown() {
        source.close()
        target.close()
    }

    private fun drink(updated: String, taps: Map<Int, Int>) =
        intakeOf("d1", "06-01", updated).copy(source = IntakeSource.DRINK, drinkTypeId = null, liters = 0.5, drinkTaps = taps)

    private suspend fun BackupEnv.intakes() = db.intakeDao().getAll().map { it.toDomain() }

    @Test fun roundtripKeepsTaps() = runBlocking {
        source.put(drink("06-01T00:00:00", mapOf(500 to 2)))
        val file = source.export()
        target.import(file, ImportMode.REPLACE)
        assertEquals(mapOf(500 to 2), target.intakes().single().drinkTaps)
        assertEquals(file, target.export())
    }

    @Test fun fileWithoutFieldImportsEmpty() = runBlocking {
        source.put(drink("06-01T00:00:00", mapOf(500 to 2)))
        target.import(editRecords(source.export(), "intake") { it.remove("drinkTaps") }, ImportMode.REPLACE)
        assertEquals(emptyMap(), target.intakes().single().drinkTaps)
    }

    @Test fun invalidValuesAreSanitizedNotRejected() = runBlocking {
        source.put(drink("06-01T00:00:00", mapOf(500 to 2)))
        val bad = editRecords(source.export(), "intake") {
            it["drinkTaps"] = JsonObject(mapOf("500" to JsonPrimitive(0), "-1" to JsonPrimitive(3), "x" to JsonPrimitive(1)))
        }
        target.import(bad, ImportMode.REPLACE)
        assertEquals(emptyMap(), target.intakes().single().drinkTaps)
    }

    @Test fun mergeNewerVersionWinsWithoutSumming() = runBlocking {
        target.put(drink("06-01T00:00:00", mapOf(500 to 1)))
        source.put(drink("06-02T00:00:00", mapOf(500 to 3)))
        target.import(source.export(), ImportMode.MERGE)
        assertEquals(mapOf(500 to 3), target.intakes().single().drinkTaps)

        val older = BackupEnv()
        older.put(drink("06-01T12:00:00", mapOf(500 to 9)))
        target.import(older.export(), ImportMode.MERGE)
        older.close()
        assertEquals(mapOf(500 to 3), target.intakes().single().drinkTaps)
    }
}
