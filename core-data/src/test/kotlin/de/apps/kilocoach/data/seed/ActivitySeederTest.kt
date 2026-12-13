// Diese Testdatei prüft ActivitySeeder mit einer Datei-Datenbank (Robolectric): die drei Start-Typen existieren genau einmal,
// erneutes Öffnen legt keine Dubletten an und ein gelöschter Start-Typ kommt nicht zurück.
package de.apps.kilocoach.data.seed

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.db.KilocoachDatabase
import de.apps.kilocoach.data.repository.RoomActivityTypeRepository
import de.apps.kilocoach.domain.seed.ActivityTypeSeeds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class ActivitySeederTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "activity-seeder-test.db"

    private fun open(): KilocoachDatabase =
        KilocoachDatabase.build(context, listOf(ActivitySeeder()), name).also { it.openHelper.writableDatabase }

    private fun types(db: KilocoachDatabase) = runBlocking { RoomActivityTypeRepository(db).observeAll().first() }

    @Test
    fun seedsExistOnceDoNotDuplicateAndStayDeleted() {
        context.deleteDatabase(name)
        val first = open()
        val seeded = types(first)
        assertEquals(ActivityTypeSeeds.ALL.map { it.id }.sorted(), seeded.map { it.id }.sorted())
        assertEquals(ActivityTypeSeeds.ALL.toSet(), seeded.toSet())
        assertEquals(setOf("Gehen", "Joggen", "Radfahren 20 km/h"), seeded.map { it.name }.toSet())
        first.close()

        val second = open()
        assertEquals(3, types(second).size)
        runBlocking { RoomActivityTypeRepository(second).delete(ActivityTypeSeeds.JOGGING.id) }
        second.close()

        val third = open()
        assertEquals(2, types(third).size)
        third.close()
        context.deleteDatabase(name)
    }
}
