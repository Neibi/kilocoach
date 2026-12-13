// Diese Datei definiert die Status-Farben der App (Defizit grün, Überschuss rot, gedämpft grau) als Theme-Tokens, hell und dunkel.
// KilocoachTheme (Theme.kt) stellt sie über LocalStatusColors bereit; die Tagesleiste der Wochenkarten (feature-dashboard, DayStrip.kt) liest sie.
// Farbe trägt nie allein: Pfeil, Zeichen und contentDescription tragen die Aussage mit. Rot meint „mehr gegessen als verbraucht“, nicht „schlecht“.
package de.apps.kilocoach.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/** Farben für Tagesstatus: [deficit] (grün), [surplus] (rot), [muted] (grau); Kontrast ≥ 4,5:1 gegen die Kartenfläche. */
@Immutable
data class StatusColors(val deficit: Color, val surplus: Color, val muted: Color)

/** Werte für das helle Theme. */
val LightStatusColors = StatusColors(
    deficit = Color(0xFF1B6E3A),
    surplus = Color(0xFFB3261E),
    muted = Color(0xFF5F6368),
)

/** Werte für das dunkle Theme. */
val DarkStatusColors = StatusColors(
    deficit = Color(0xFF7FD99A),
    surplus = Color(0xFFF2B8B5),
    muted = Color(0xFFC4C7C5),
)

/** Aktuelle Status-Farben; Standard hell, [KilocoachTheme] setzt je nach System. */
val LocalStatusColors = compositionLocalOf { LightStatusColors }
