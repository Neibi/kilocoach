// Diese Testdatei prüft das optionale Backup-Feld `composition` je Zufuhr-Eintrag (D-90): Rundreise mit REPLACE und MERGE, alte Datei ohne Feld, kaputtes Feld.
// Getestet werden JsonBackupService, DtoMapper und CompositionCodec; Hilfen stehen in BackupTestSupport.kt.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.at
import de.apps.kilocoach.data.mapper.toDomain
import de.apps.kilocoach.domain.meal.EstimatedComponent
import de.apps.kilocoach.domain.meal.KcalSource
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.meal.MealEstimate
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.ImportMode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class CompositionBackupTest {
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

    private val comp = MealComposition.fromEstimate(
        MealEstimate("Pasta", listOf(EstimatedComponent("Spaghetti", 250, 150.0), EstimatedComponent("Soße", 150, 110.0))),
    ).setFood("c1", "Tomatensoße", 40.0, KcalSource.BLS, "G1").setComponentGrams("c0", 200).composition

    private fun photo(updated: String, c: MealComposition? = comp) =
        intakeOf("p1", "06-01", updated).copy(source = IntakeSource.PHOTO_AI, composition = c)

    private suspend fun BackupEnv.intakes() = db.intakeDao().getAll().map { it.toDomain() }

    @Test fun replaceKeepsComposition() = runBlocking {
        source.put(photo("06-01T00:00:00"))
        val file = source.export()
        target.import(file, ImportMode.REPLACE)
        assertEquals(comp, target.intakes().single().composition)
        assertEquals(file, target.export())
    }

    @Test fun mergeTakesCompositionWithNewerEntry() = runBlocking {
        target.put(photo("06-01T00:00:00", null))
        source.put(photo("06-02T00:00:00"))
        target.import(source.export(), ImportMode.MERGE)
        assertEquals(comp, target.intakes().single().composition)

        val other = BackupEnv()
        other.put(photo("06-01T00:00:00", null))
        target.import(other.export(), ImportMode.MERGE)
        other.close()
        assertEquals(comp, target.intakes().single().composition)
    }

    @Test fun fileWithoutFieldImportsWithNull() = runBlocking {
        source.put(photo("06-01T00:00:00"))
        val old = editRecords(source.export(), "intake") { it.remove("composition") }
        val result = target.import(old, ImportMode.REPLACE)
        assertNull(target.intakes().single().composition)
        assertEquals(1, result.perType.getValue(de.apps.kilocoach.domain.repository.BackupDataType.INTAKE).added)
    }

    @Test fun brokenFieldImportsEntryWithNull() = runBlocking {
        source.put(photo("06-01T00:00:00"))
        val bad = editRecords(source.export(), "intake") { it["composition"] = JsonPrimitive("kaputt") }
        target.import(bad, ImportMode.REPLACE)
        val e = target.intakes().single()
        assertNull(e.composition)
        assertEquals(at("06-01T00:00:00"), e.updatedAt)
    }

    private val dishComp = MealComposition.empty("Pasta")
        .addComponent("Nudeln", 200, 150.0, KcalSource.USER)
        .addComponent("Sauce", 100, 80.0, KcalSource.BLS, "G1")

    private suspend fun BackupEnv.dishes() = db.dishDao().getAll().map { it.toDomain() }

    @Test fun dishRoundtripKeepsComposition() = runBlocking {
        source.put(dishOf("d1", "Pasta", "06-01T00:00:00").copy(composition = dishComp), dishOf("d2", "Suppe", "06-01T00:00:00"))
        val file = source.export()
        target.import(file, ImportMode.REPLACE)
        assertEquals(listOf(dishComp, null), target.dishes().sortedBy { it.id }.map { it.composition })
        assertEquals(file, target.export())
    }

    @Test fun dishFileWithoutFieldImportsWithNull() = runBlocking {
        source.put(dishOf("d1", "Pasta", "06-01T00:00:00").copy(composition = dishComp))
        val old = editRecords(source.export(), "dishes") { it.remove("composition") }
        target.import(old, ImportMode.REPLACE)
        assertNull(target.dishes().single().composition)
    }
}
