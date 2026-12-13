// Diese Testdatei prüft den reinen Mapper buildStreakCardState und pickVariant (StreakCardState.kt) mit handgebauten DaySummary-Listen (Ziel 300, Starttag 1. Juni 2026).
// Sie deckt die Zustände S1, S2, S3, S5, S7 aus docs/gamification.md, Balken (D-107), Kette, Zeilenwahl, den Chip, die Gestern-Zeile je Kategorie, die Variantenwahl und den Wechsel des logischen Tages ab.
// Es gibt keine Android-Ressourcen; die Texte in strings.xml prüft StreakStringsTest.
package de.apps.kilocoach.dashboard.gamification

import de.apps.kilocoach.dashboard.weeks.DayCellKind
import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.format.formatKcal
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StreakCardStateTest {
    private val start = LogicalDate.parse("2026-06-01")
    private val today = LogicalDate.parse("2026-06-10") // Mittwoch

    private fun d(text: String) = LogicalDate.parse(text)

    private fun epoch(day: Long) = LogicalDate(java.time.LocalDate.ofEpochDay(day))

    private fun day(date: LogicalDate, balance: Int = -300, status: DayStatus = DayStatus.CLOSED) =
        DaySummary(date, 80.0, 1730.0, 1.2, 300, 0.0, 2000, 2000 + balance, 1530, balance, status)

    /** Eingetragene Tage `from..to` (Juni 2026). */
    private fun entered(from: Int, to: Int, balance: Int = -300) =
        (from..to).map { day(d("2026-06-%02d".format(it)), balance) }

    private fun build(summaries: List<DaySummary>, now: LogicalDate = today) = buildStreakCardState(summaries, now, start)

    @Test fun `S7 am Starttag ist die Karte ausgeblendet`() {
        assertNull(build(listOf(day(start, status = DayStatus.OPEN)), now = start))
    }

    @Test fun `S1 Serie laeuft mit 5 Tagen`() {
        val card = assertNotNull(build(entered(5, 9)))
                assertEquals(5, card.days)
        assertEquals(StreakSituation.GOAL, card.line.situation) // gestern eingetragen: Gestern-Zeile
    }

    @Test fun `S2 Serie mit einem Tag hat keine Zahl`() {
        val card = assertNotNull(build(entered(9, 9)))
        assertEquals(1, card.days)
        assertEquals(StreakSituation.GOAL, card.line.situation)
    }

    @Test fun `S3 Serie wartet, Serien-Zeile oeffnet gestern, keine Gestern-Zeile`() {
        val card = assertNotNull(build(entered(5, 8) + day(d("2026-06-09"), status = DayStatus.OPEN)))
        assertEquals(StreakSituation.WAITING, card.line.situation)
        assertEquals(4, card.line.number)
        assertEquals(4, card.days)
        assertEquals(d("2026-06-09"), card.yesterdayDate)
    }

    @Test fun `S5 Fresh ohne Zahl`() {
        val card = assertNotNull(build(entered(3, 3)))
        assertEquals(StreakSituation.FRESH, card.line.situation)
        assertNull(card.line.number)
        assertEquals(0, card.days)
    }

    @Test fun `Balken bei 12 Tagen zwischen 7 und 14`() {
        val card = assertNotNull(build(entered(1, 9)))
        assertEquals(9, card.days)
        assertEquals(7, card.milestonePrev)
        assertEquals(14, card.milestoneNext)
        assertEquals(2f / 7f, card.progress, 1e-4f)
        val twelve = assertNotNull(buildStreakCardState(entered(1, 12), d("2026-06-13"), start))
        assertEquals(12, twelve.days)
        assertEquals(5f / 7f, twelve.progress, 1e-4f)
    }

    @Test fun `Kette ist Mo bis So, heute Umriss, Zukunft nicht antippbar`() {
        val card = assertNotNull(build(entered(3, 7) + day(d("2026-06-08"), status = DayStatus.OPEN) + day(d("2026-06-09"), 100)))
        assertEquals((8..14).map { d("2026-06-%02d".format(it)) }, card.chain.map { it.date })
        assertEquals(DayCellKind.OPEN_PAST, card.chain[0].kind)
        assertEquals(DayCellKind.SURPLUS, card.chain[1].kind)
        assertEquals(ChainPhase.TODAY, card.chain[2].phase)
        assertTrue(card.chain[2].isToday)
        assertTrue(card.chain.drop(3).all { it.phase == ChainPhase.FUTURE })
        assertEquals(ChainPhase.PAST, card.chain[0].phase)
    }

    @Test fun `Kette markiert Tage vor dem Starttag`() {
        val card = assertNotNull(build(entered(2, 3), d("2026-06-04"))) // Do 4. Juni, Start Mo 1. Juni
        assertEquals(7, card.chain.size)
        val late = assertNotNull(buildStreakCardState(entered(3, 3), d("2026-06-04"), d("2026-06-03")))
        assertEquals(listOf(ChainPhase.BEFORE_START, ChainPhase.BEFORE_START, ChainPhase.PAST, ChainPhase.TODAY), late.chain.take(4).map { it.phase })
    }

    @Test fun `Zeilenwahl Waiting vor Gestern vor Serie, Serien-Text bei Fresh`() {
        val waiting = assertNotNull(build(entered(5, 8) + day(d("2026-06-09"), status = DayStatus.OPEN)))
        assertEquals(StreakSituation.WAITING, waiting.line.situation)
        val running = assertNotNull(build(entered(5, 9)))
        assertEquals(StreakSituation.GOAL, running.line.situation)
        val fresh = assertNotNull(build(entered(3, 3)))
        assertEquals(StreakSituation.FRESH, fresh.line.situation)
    }

    @Test fun `Woche gepflegt W1 ja W2 nein`() {
        val sunday = d("2026-06-14")
        assertTrue(assertNotNull(build(entered(8, 12), sunday)).showWeekTendedBadge) // 5 von 7
        assertFalse(assertNotNull(build(entered(8, 11), sunday)).showWeekTendedBadge) // 4 von 7
    }

    @Test fun `Gestern-Zeile gehoert zur Kategorie und traegt die Bilanz`() {
        fun yesterday(balance: Int, status: DayStatus = DayStatus.CLOSED) =
            assertNotNull(assertNotNull(build(entered(5, 8) + day(d("2026-06-09"), balance, status))).line)
        assertEquals(StreakSituation.GOAL, yesterday(-300).situation)
        assertEquals(StreakSituation.SLIGHT_DEFICIT, yesterday(-120).situation)
        assertEquals(StreakSituation.BALANCED, yesterday(0).situation)
        assertEquals(StreakSituation.SMALL_SURPLUS, yesterday(80).situation)
        assertEquals(80, yesterday(80).number)
        assertEquals("+80 kcal", formatKcal(yesterday(80).number!!, signed = true))
        assertEquals(StreakSituation.SURPLUS, yesterday(320).situation)
        assertEquals("+320 kcal", formatKcal(yesterday(320).number!!, signed = true))
        assertEquals(StreakSituation.VERY_LARGE_DEFICIT, yesterday(-650).situation)
        assertEquals("−650 kcal", formatKcal(yesterday(-650).number!!, signed = true))
        assertEquals(StreakSituation.INVALID, yesterday(-900, DayStatus.INVALID).situation)
        assertNull(yesterday(-900, DayStatus.INVALID).number)
        assertNull(yesterday(0).number)
    }

    @Test fun `Variante folgt pickVariant mit Situationsindex`() {
        val card = assertNotNull(build(entered(5, 9)))
        assertEquals(today.value.toEpochDay() + 4, card.line.seed) // GOAL
        assertEquals(pickVariant(today, 4, 4), pickVariant(card.line.seed, 4))
    }

    @Test fun `pickVariant Beispielwerte`() {
        val day = epoch(20_000)
        assertEquals(0, pickVariant(day, 0, 5))
        assertEquals(4, pickVariant(day, 4, 5))
        assertEquals(3, pickVariant(day, 7, 4))
        assertEquals(1, pickVariant(epoch(20_001), 0, 5))
        assertEquals(0, pickVariant(epoch(20_005), 0, 5))
        assertEquals(pickVariant(day, 3, 4), pickVariant(day, 3, 4))
    }

    @Test fun `pickVariant bleibt bei negativen Epochentagen im Bereich`() {
        val day = epoch(-7)
        for (index in 0..10) assertTrue(pickVariant(day, index, 3) in 0 until 3)
        assertEquals(2, pickVariant(day, 0, 3)) // floorMod(-7, 3)
    }

    @Test fun `Wechsel des logischen Tages laesst die Serie wachsen`() {
        val before = assertNotNull(build(entered(7, 9))) // 02:30 am 10. Juni, heute noch 9./10.
        val after = assertNotNull(build(entered(7, 10), d("2026-06-11"))) // ab 03:00: heute = 11. Juni
        assertEquals(3, before.days)
        assertEquals(4, after.days)
    }
}
