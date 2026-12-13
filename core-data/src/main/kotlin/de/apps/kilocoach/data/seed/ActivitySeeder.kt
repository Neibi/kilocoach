// Diese Datei fügt beim erstmaligen Anlegen der Datenbank die Start-Aktivitätstypen aus ActivityTypeSeeds (core-domain) per SQL ein.
// Sie wird in :app (AppContainer) bei KilocoachDatabase.build registriert und von SeedCallback nur im onCreate aufgerufen;
// gelöschte Start-Typen kommen daher nie zurück (D-75).
package de.apps.kilocoach.data.seed

import androidx.sqlite.db.SupportSQLiteDatabase
import de.apps.kilocoach.data.db.DatabaseSeeder
import de.apps.kilocoach.domain.seed.ActivityTypeSeeds

class ActivitySeeder : DatabaseSeeder {
    override fun seed(db: SupportSQLiteDatabase) {
        ActivityTypeSeeds.ALL.forEach { t ->
            db.execSQL(
                "INSERT INTO activity_type (id, updatedAt, name, kind, met, hcExerciseType) VALUES (?, ?, ?, 'MET', ?, ?)",
                arrayOf<Any?>(t.id, t.updatedAt.toEpochMilli(), t.name, t.met, t.hcExerciseType),
            )
        }
    }
}
