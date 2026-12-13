// Diese Datei definiert das Interface für die sichere Ablage des API-Keys.
// Implementiert wird es in core-data (Aufgabe 06) verschlüsselt auf Android.
// Genutzt wird es von der KI-Anbindung und den Einstellungen.
package de.apps.kilocoach.domain.repository

/**
 * Ablage für Geheimnisse. Der API-Key liegt ausschließlich hier, nie in Einstellungen, Logs, Git oder Export.
 */
interface SecretStore {

    /** Liefert den Wert zu [key] oder `null`. */
    suspend fun get(key: String): String?

    /** Speichert [value] unter [key]. */
    suspend fun put(key: String, value: String)

    /** Entfernt den Wert zu [key]. */
    suspend fun clear(key: String)
}
