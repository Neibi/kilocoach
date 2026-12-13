// Diese Datei enthält die aktuelle Schema-Version und die Migrationskette für ältere Sicherungsdateien.
// Eingabe ist die rohe JSON-Wurzel einer alten Datei; jeder BackupMigrator hebt sie um genau eine Version an.
// Genutzt wird sie von BackupValidator vor dem Dekodieren; die Produktivliste ist leer, solange es nur Schema v1 gibt.
package de.apps.kilocoach.data.backup

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Aktuelle Version des JSON-Schemas ([D4], Aufgabe 07). */
const val CURRENT_SCHEMA_VERSION = 1

/** Hebt eine Datei von [fromVersion] auf `fromVersion + 1` an. `schemaVersion` setzt die [MigrationChain]. */
interface BackupMigrator {
    val fromVersion: Int
    fun migrate(root: JsonObject): JsonObject
}

/** Wendet [migrators] nacheinander an, bis [CURRENT_SCHEMA_VERSION] erreicht ist. */
class MigrationChain(migrators: List<BackupMigrator> = emptyList()) {
    private val byVersion = migrators.associateBy { it.fromVersion }

    /** Liefert die auf die aktuelle Version gehobene Wurzel, oder `null`, wenn ein Glied der Kette fehlt. */
    fun migrate(root: JsonObject, from: Int): JsonObject? {
        var version = from
        var current = root
        while (version < CURRENT_SCHEMA_VERSION) {
            val migrator = byVersion[version] ?: return null
            version += 1
            current = JsonObject(migrator.migrate(current) + ("schemaVersion" to JsonPrimitive(version)))
        }
        return current
    }
}
