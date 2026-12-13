// Diese Datei testet, dass ein registrierter DatabaseSeeder beim Anlegen der Datenbank genau einmal läuft.
// Dazu wird eine Datei-Datenbank über KilocoachDatabase.build zweimal geöffnet; das zweite Öffnen darf nicht erneut seeden.
// Getestet wird SeedCallback aus DatabaseSeeder.kt.
package de.apps.kilocoach.data.db

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class DatabaseSeederTest {
    @Test
    fun seederRunsExactlyOnceOnCreation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "seeder-test.db"
        context.deleteDatabase(name)
        var calls = 0
        val seeder = DatabaseSeeder { calls++ }

        val first = KilocoachDatabase.build(context, listOf(seeder), name)
        first.openHelper.writableDatabase
        first.close()
        assertEquals(1, calls)

        val second = KilocoachDatabase.build(context, listOf(seeder), name)
        second.openHelper.writableDatabase
        second.close()
        assertEquals(1, calls)
        context.deleteDatabase(name)
    }
}
