// Diese Datei definiert den Ladezustand Loadable für Werte, die erst aus einer Quelle (z. B. Room)
// eintreffen müssen. Er ist reiner Kotlin-Code ohne Compose; :app nutzt ihn für die Startentscheidung
// (Start.kt, StartViewModel), spätere Feature-ViewModels können ihn ebenfalls verwenden.
package de.apps.kilocoach.ui.state

/** Ladezustand eines Werts: [Loading], solange noch nichts eingetroffen ist, danach [Loaded]. */
sealed interface Loadable<out T> {
    /** Der Wert ist noch nicht verfügbar. */
    data object Loading : Loadable<Nothing>

    /** Der Wert ist verfügbar; [value] darf bei nullbarem [T] auch `null` sein (z. B. kein Profil). */
    data class Loaded<out T>(val value: T) : Loadable<T>
}
