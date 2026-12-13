// Diese Datei enthält die reine Farblogik der Tagesbilanz im Tagescheck: balanceTone ordnet Bilanz und Gültigkeit einem BalanceTone zu.
// Die Grenze stammt aus AchievementRules (core-domain); DayCheckScreen bildet den Ton auf die Farben aus LocalStatusColors (core-ui) ab.
package de.apps.kilocoach.dashboard.daycheck

import de.apps.kilocoach.domain.gamification.AchievementRules

/** Farbton der Bilanz: grün, rot, neutral oder grau. Die Farbe trägt nie allein, das Vorzeichen bleibt sichtbar. */
enum class BalanceTone { DEFICIT, SURPLUS, NEUTRAL, MUTED }

/** −500…−1 [BalanceTone.DEFICIT], 0 [BalanceTone.NEUTRAL], > 0 [BalanceTone.SURPLUS], darunter oder bei [invalid] [BalanceTone.MUTED]. */
fun balanceTone(balance: Int, invalid: Boolean): BalanceTone = when {
    invalid || balance < AchievementRules.GOAL_MIN_BALANCE -> BalanceTone.MUTED
    balance < 0 -> BalanceTone.DEFICIT
    balance == 0 -> BalanceTone.NEUTRAL
    else -> BalanceTone.SURPLUS
}
