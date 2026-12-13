// Diese Testdatei prüft die optionalen Backup-Felder `origin` und `favorite` je Gericht (D-113): Rundreise mit PHOTO/BARCODE/true und Import einer Datei ohne die Felder (ergibt MANUAL/false).
// Getestet werden JsonBackupService und DtoMapper; Hilfen stehen in BackupTestSupport.kt.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.mapper.toDomain
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.repository.ImportMode
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class DishOriginBackupTest {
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

    private suspend fun BackupEnv.dishes() = db.dishDao().getAll().map { it.toDomain() }

    @Test fun roundtripKeepsOriginAndFavorite() = runBlocking {
        source.put(
            dishOf("d1", "Pasta", "06-01T00:00:00").copy(origin = DishOrigin.PHOTO, favorite = true),
            dishOf("d2", "Riegel", "06-01T00:00:00").copy(origin = DishOrigin.BARCODE),
            dishOf("d3", "Suppe", "06-01T00:00:00"),
        )
        val file = source.export()
        target.import(file, ImportMode.REPLACE)
        assertEquals(
            mapOf("d1" to (DishOrigin.PHOTO to true), "d2" to (DishOrigin.BARCODE to false), "d3" to (DishOrigin.MANUAL to false)),
            target.dishes().associate { it.id to (it.origin to it.favorite) },
        )
        assertEquals(file, target.export())
    }

    @Test fun fileWithoutFieldsImportsAsManualNotFavorite() = runBlocking {
        source.put(dishOf("d1", "Pasta", "06-01T00:00:00").copy(origin = DishOrigin.PHOTO, favorite = true))
        target.import(editRecords(source.export(), "dishes") { it.remove("origin"); it.remove("favorite") }, ImportMode.REPLACE)
        val dish = target.dishes().single()
        assertEquals(DishOrigin.MANUAL, dish.origin)
        assertEquals(false, dish.favorite)
    }
}
