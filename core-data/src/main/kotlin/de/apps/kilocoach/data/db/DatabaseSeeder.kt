// Diese Datei definiert DatabaseSeeder und den Callback, der beim erstmaligen Anlegen der Datenbank alle Seeder aufruft.
// Die Seeder (z. B. Getränke, Aktivitätstypen) kommen aus :app bzw. späteren Aufgaben; hier gibt es keine Seed-Daten.
// Genutzt wird SeedCallback von KilocoachDatabase.build.
package de.apps.kilocoach.data.db

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/** Füllt eine frisch angelegte Datenbank mit Startdaten. Läuft synchron im Room-`onCreate`. */
fun interface DatabaseSeeder {
    /** [db] ist die [KilocoachDatabase] noch im Anlegen; Zugriff nur über den übergebenen Handle. */
    fun seed(db: SupportSQLiteDatabase)
}

/** `onCreate` läuft von Room genau einmal je neu angelegter Datenbankdatei; dort werden alle Seeder aufgerufen. */
class SeedCallback(private val seeders: List<DatabaseSeeder>) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        seeders.forEach { it.seed(db) }
    }
}
