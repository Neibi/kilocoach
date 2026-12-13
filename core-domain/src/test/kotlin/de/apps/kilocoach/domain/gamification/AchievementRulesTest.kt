// Diese Testdatei prüft AchievementRules mit direkt gebauten DaySummary-Listen (Beispiele S1-S12, W1-W7, P1-P9, Grenzen).
// Referenzwoche ist Mo 07.12. bis So 13.12.2026 in Europe/Berlin; Start und heute variieren je Test.
// Sie sichert [U5] und D-100 (Serie, Plaketten, Tagesziel, Kategorien).
package de.apps.kilocoach.domain.gamification

import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.balance.WeekAggregator
import de.apps.kilocoach.domain.gamification.AchievementRules.category
import de.apps.kilocoach.domain.gamification.AchievementRules.isGoalReached
import de.apps.kilocoach.domain.gamification.AchievementRules.isWeekTended
import de.apps.kilocoach.domain.gamification.AchievementRules.nextMilestone
import de.apps.kilocoach.domain.gamification.AchievementRules.previousMilestone
import de.apps.kilocoach.domain.gamification.AchievementRules.streak
import de.apps.kilocoach.domain.gamification.AchievementRules.weekBadges
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.LogicalWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AchievementRulesTest {
    private val berlin = ZoneId.of("Europe/Berlin")
    private fun d(text: String) = LogicalDate.parse(text)
    private val longAgo = d("2026-01-01")
    private val week = LogicalWeek.weekOf(d("2026-12-07"))

    // Wochentage Mo 07.12. = 7 ... So 13.12. = 13
    private fun dec(day: Int) = d("2026-12-%02d".format(day))

    private fun day(
        date: LogicalDate,
        balance: Int = -300,
        status: DayStatus = DayStatus.CLOSED,
        target: Int = 300,
    ) = DaySummary(
        date = date, trendKg = 80.0, bmr = 1730.0, baseFactor = 1.2, targetDeficit = target, activityKcal = 0.0,
        tdee = 2400, intakeKcal = 2400 + balance, minIntake = 1530, balance = balance, status = status,
    )

    private fun entered(vararg days: Int) = days.map { day(dec(it)) }
    private fun summary(balance: Int, target: Int = 300, status: DayStatus = DayStatus.CLOSED) =
        day(dec(7), balance, status, target)

    // ---- Serie ----

    @Test fun `S1 Laeuft 3 mit Plakette`() {
        val s = streak(entered(7, 8, 9), dec(10), longAgo)
        assertEquals(StreakState.Running(3), s)
    }

    @Test fun `S2 Serie wartet 3`() {
        val s = streak(entered(7, 8, 9), dec(11), longAgo)
        assertEquals(StreakState.Waiting(3), s)
    }

    @Test fun `S3 Neue Serie hinter der Luecke`() {
        assertEquals(StreakState.Fresh, streak(entered(7), dec(11), longAgo))
    }

    @Test fun `S4 UNGUELTIG setzt fort`() {
        val list = listOf(day(dec(7)), day(dec(8), -900, DayStatus.INVALID), day(dec(9)))
        assertEquals(StreakState.Running(3), streak(list, dec(10), longAgo))
    }

    @Test fun `S5 Starttag Mittwoch Laeuft 1`() {
        val list = entered(8, 9) // Di liegt vor dem Start
        assertEquals(StreakState.Running(1), streak(list, dec(10), dec(9)))
    }

    @Test fun `S6 y minus 1 vor dem Starttag ist Neue Serie`() {
        assertEquals(StreakState.Fresh, streak(emptyList(), dec(10), dec(9)))
        assertEquals(StreakState.Fresh, streak(entered(8), dec(10), dec(9)))
    }

    @Test fun `S7 Starttag gleich heute ist None`() {
        assertEquals(StreakState.None, streak(emptyList(), dec(10), dec(10)))
        assertEquals(StreakState.None, streak(emptyList(), dec(9), dec(10)))
    }

    @Test fun `S8 heute zaehlt nicht`() {
        val list = entered(7, 8) + day(dec(9), -100, DayStatus.OPEN)
        assertEquals(StreakState.Running(2), streak(list, dec(9), longAgo))
    }

    @Test fun `S9 und S10 Wechsel um 03 Uhr`() {
        val list = entered(7, 8, 9)
        val at0230 = ZonedDateTime.of(2026, 12, 10, 2, 30, 0, 0, berlin).toInstant()
        val at0300 = ZonedDateTime.of(2026, 12, 10, 3, 0, 0, 0, berlin).toInstant()
        val before = list.take(2) + day(dec(9), -100, DayStatus.OPEN)
        assertEquals(StreakState.Running(2), streak(before, LogicalDay.of(at0230, berlin), longAgo))
        assertEquals(StreakState.Running(3), streak(list, LogicalDay.of(at0300, berlin), longAgo))
    }

    @Test fun `S11 Luecke trennt`() {
        assertEquals(StreakState.Running(1), streak(entered(7, 8, 10), dec(11), longAgo))
    }

    @Test fun `S12 Nachtrag repariert Serie wartet`() {
        assertEquals(StreakState.Running(4), streak(entered(7, 8, 9, 10), dec(11), longAgo))
    }

    @Test fun `Zeitumstellung aendert die Serie nicht`() {
        for ((nightStart, expected) in listOf("2026-10-24" to "2026-10-25", "2026-03-28" to "2026-03-29")) {
            val start = d(nightStart)
            val list = listOf(day(start.minusDays(2)), day(start.minusDays(1)), day(start))
            val instant = ZonedDateTime.of(start.value.plusDays(1), java.time.LocalTime.of(1, 30), berlin).toInstant()
            val today = LogicalDay.of(instant, berlin)
            assertEquals(start, today) // 01:30; 02:30 existiert am 29.03. nicht gehört noch zum Vortag
            assertEquals(StreakState.Running(2), streak(list, today, longAgo))
            val later = LogicalDay.of(ZonedDateTime.of(start.value.plusDays(1), java.time.LocalTime.of(3, 0), berlin).toInstant(), berlin)
            assertEquals(d(expected), later)
            assertEquals(StreakState.Running(3), streak(list, later, longAgo))
        }
    }

    @Test fun `Streak-Marken an den Grenzen`() {
        val expected = mapOf(
            0 to (0 to 3), 2 to (0 to 3), 3 to (3 to 7), 13 to (7 to 14), 14 to (14 to 30),
            100 to (100 to 200), 101 to (100 to 200), 250 to (200 to 300),
        )
        expected.forEach { (days, pair) ->
            assertEquals(pair.first, previousMilestone(days), "prev $days")
            assertEquals(pair.second, nextMilestone(days), "next $days")
        }
    }

    // ---- Kategorien ----

    @Test fun `Kategorien Ziel 300`() {
        val expected = listOf(
            -501 to DayCategory.VERY_LARGE_DEFICIT, -500 to DayCategory.GOAL, -241 to DayCategory.GOAL,
            -240 to DayCategory.GOAL, -239 to DayCategory.SLIGHT_DEFICIT, -1 to DayCategory.SLIGHT_DEFICIT,
            0 to DayCategory.BALANCED, 1 to DayCategory.SMALL_SURPLUS, 200 to DayCategory.SMALL_SURPLUS,
            201 to DayCategory.SURPLUS,
        )
        for ((balance, cat) in expected) assertEquals(cat, category(summary(balance)), "balance $balance")
    }

    @Test fun `UNGUELTIG ist nie Ziel und OFFEN hat keine Kategorie`() {
        for (b in listOf(-300, -650)) {
            val s = summary(b, status = DayStatus.INVALID)
            assertEquals(DayCategory.INVALID, category(s))
            assertFalse(isGoalReached(s))
        }
        val open = summary(-300, status = DayStatus.OPEN)
        assertNull(category(open))
        assertFalse(isGoalReached(open))
    }

    @Test fun `Grenzen bei Ziel 100 125 und 500`() {
        assertEquals(DayCategory.GOAL, category(summary(-80, 100)))
        assertEquals(DayCategory.SLIGHT_DEFICIT, category(summary(-79, 100)))
        assertEquals(DayCategory.GOAL, category(summary(-400, 500)))
        assertEquals(DayCategory.SLIGHT_DEFICIT, category(summary(-399, 500)))
        assertEquals(DayCategory.GOAL, category(summary(-100, 125)))
        assertEquals(DayCategory.SLIGHT_DEFICIT, category(summary(-99, 125)))
        assertTrue(isGoalReached(summary(-500, 500)))
        assertFalse(isGoalReached(summary(-501, 500)))
    }

    // ---- Woche gepflegt ----

    @Test fun `W1 bis W3 volle Woche`() {
        assertTrue(isWeekTended(entered(7, 8, 9, 10, 11), week, longAgo, dec(12)))
        assertFalse(isWeekTended(entered(7, 8, 9, 10), week, longAgo, dec(12)))
        val mixed = entered(7, 8, 9) + day(dec(10), -900, DayStatus.INVALID) + day(dec(11), -900, DayStatus.INVALID)
        assertTrue(isWeekTended(mixed, week, longAgo, dec(12)))
    }

    @Test fun `W4 Teilwoche ab Do ohne Sonntag nein`() {
        assertFalse(isWeekTended(entered(10, 11, 12), week, dec(10), dec(13)))
        // Dashboard am Sonntag: auch Do-Sa vollstaendig bleibt nein, weil heute nicht zaehlt
        assertFalse(isWeekTended(entered(10, 11, 12, 13), week, dec(10), dec(13)))
    }

    @Test fun `W5 und W6 abgelaufene Teilwoche auf der Wochenkarte`() {
        val summary4 = WeekAggregator.summarize(week, entered(10, 11, 12, 13), dec(10), dec(14))
        assertTrue(weekBadges(entered(10, 11, 12, 13), summary4, dec(10), dec(14)).tended)
        val summary2 = WeekAggregator.summarize(week, entered(12, 13), dec(12), dec(14))
        assertTrue(weekBadges(entered(12, 13), summary2, dec(12), dec(14)).tended)
    }

    @Test fun `W7 heute Montag und Woche vor dem Start`() {
        val nextWeek = LogicalWeek.weekOf(dec(14))
        assertFalse(isWeekTended(entered(7, 8, 9), nextWeek, longAgo, dec(14)))
        assertFalse(isWeekTended(entered(7, 8, 9), week, dec(14), dec(14))) // n = 0
    }

    // ---- Wochenplaketten ----

    private fun badges(days: List<DaySummary>, today: LogicalDate = dec(14), start: LogicalDate = longAgo): WeekBadges =
        weekBadges(days, WeekAggregator.summarize(week, days, start, today), start, today)

    private fun avgDays(vararg balances: Int) = balances.mapIndexed { i, b -> day(dec(7 + i), b) }

    @Test fun `P1 bis P6 Leicht im Minus`() {
        assertTrue(badges(avgDays(-80, -80, -80)).slightlyNegative) // P1
        assertFalse(badges(avgDays(20, 20, 20)).slightlyNegative) // P2
        assertFalse(badges(avgDays(-600, -600, -600)).slightlyNegative) // P3
        assertFalse(badges(avgDays(-80, -80)).slightlyNegative) // P4
        assertTrue(badges(avgDays(-500, -500, -500)).slightlyNegative) // P5
        assertFalse(badges(avgDays(-150, -120, 270)).slightlyNegative) // P6
    }

    @Test fun `P7 Kontrollbeispiel T9`() {
        val b = badges(avgDays(-150, -120, 30))
        assertTrue(b.slightlyNegative)
        assertEquals(0, b.goalDays)
    }

    @Test fun `P8 Rundung und Tagesziele`() {
        val b = badges(avgDays(-261, -300, -100, -510)) // Mittel -292,75 -> -293
        assertTrue(b.slightlyNegative)
        assertEquals(2, b.goalDays)
    }

    @Test fun `P9 UNGUELTIG zaehlt fuer keine Wochenplakette`() {
        val days = avgDays(-300, -300) + day(dec(9), -300, DayStatus.INVALID)
        val b = badges(days)
        assertEquals(1 + 1, b.goalDays)
        assertFalse(b.slightlyNegative) // nur 2 gueltige Tage
    }

    @Test fun `goalDays zaehlt nur Tage der Woche`() {
        val days = avgDays(-300) + day(dec(14), -300) + day(dec(6), -300)
        assertEquals(1, badges(days).goalDays)
    }

    // ---- Robustheit ----

    @Test fun `unsortiert doppelt und Zukunft`() {
        val list = listOf(day(dec(9)), day(dec(7)), day(dec(8)), day(dec(12)))
        assertEquals(StreakState.Running(3), streak(list, dec(10), longAgo))
        // doppelter Eintrag: der letzte gewinnt
        val dup = listOf(day(dec(9), status = DayStatus.OPEN), day(dec(9)))
        assertEquals(StreakState.Running(1), streak(dup, dec(10), longAgo))
        assertEquals(StreakState.Fresh, streak(emptyList(), dec(10), longAgo))
    }

    @Test fun `leere Liste und Zukunft bei Woche gepflegt`() {
        assertFalse(isWeekTended(emptyList(), week, longAgo, dec(12)))
        // Tage ab heute zaehlen nicht
        assertFalse(isWeekTended(entered(7, 8, 9, 10, 11), week, longAgo, dec(10)))
        assertEquals(WeekBadges(false, false, 0), badges(emptyList()))
    }
}
