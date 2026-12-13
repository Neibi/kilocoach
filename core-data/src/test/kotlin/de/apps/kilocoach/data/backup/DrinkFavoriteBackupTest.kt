// Diese Testdatei prüft das optionale Backup-Feld `favorite` je Getränkeart (D-110): Rundreise mit true und Import einer Datei ohne das Feld (ergibt false).
// Getestet werden JsonBackupService und DtoMapper; Hilfen stehen in BackupTestSupport.kt.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.mapper.toDomain
import de.apps.kilocoach.domain.repository.ImportMode
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class DrinkFavoriteBackupTest {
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

    private suspend fun BackupEnv.drinks() = db.drinkTypeDao().getAll().map { it.toDomain() }

    @Test fun roundtripKeepsFavorite() = runBlocking {
        source.put(drinkOf("k1", "Cola", "06-01T00:00:00").copy(favorite = true), drinkOf("k2", "Bier", "06-01T00:00:00"))
        val file = source.export()
        target.import(file, ImportMode.REPLACE)
        assertEquals(mapOf("k1" to true, "k2" to false), target.drinks().associate { it.id to it.favorite })
        assertEquals(file, target.export())
    }

    @Test fun fileWithoutFieldImportsAsNotFavorite() = runBlocking {
        source.put(drinkOf("k1", "Cola", "06-01T00:00:00").copy(favorite = true))
        target.import(editRecords(source.export(), "drinkTypes") { it.remove("favorite") }, ImportMode.REPLACE)
        assertEquals(false, target.drinks().single().favorite)
    }
}
