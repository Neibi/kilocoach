// Diese Datei definiert die Quelle der Tagesschritte als Interface samt Verfügbarkeitsstatus (D-96).
// Implementiert wird sie von HealthConnectStepsSource (integration-healthconnect), in Tests durch FakeStepsSource.
// Genutzt wird sie von SyncSteps und dem Einstellungsscreen (über ProfileDependencies).
package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.time.LogicalDate

/** Zustand der Schrittequelle auf dem Gerät. */
enum class StepsAvailability {
    /** Health Connect ist nutzbar. */
    AVAILABLE,

    /** Nicht installiert oder Update nötig (Android 12/13): der Nutzer kann im Play Store nachhelfen. */
    NEEDS_INSTALL,

    /** Auf diesem Gerät nicht unterstützt. */
    UNAVAILABLE,
}

/** Liefert Schritte je logischem Tag; Implementierungen werfen nie (außer bei Abbruch der Coroutine). */
interface StepsSource {
    fun availability(): StepsAvailability

    /** `true`, wenn die Leseberechtigung für Schritte erteilt ist; bei jedem Fehler `false`. */
    suspend fun hasPermission(): Boolean

    /** Summe der Schritte je logischem Tag (03:00 bis 03:00, [T1]) für [dates]; nicht lesbare Tage fehlen im Ergebnis. */
    suspend fun dailySteps(dates: List<LogicalDate>): Map<LogicalDate, Long>
}
