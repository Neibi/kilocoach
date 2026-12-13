// Diese Testdatei prüft ObserveCurrentLogicalDate mit virtueller Zeit (runTest) ohne echtes Warten.
// Die Clock liefert einen Basis-Instant plus die virtuelle Zeit des TestScheduler.
// Sie sichert, dass der Flow exakt am 03:00-Wechsel emittiert und nicht pollt.
package de.apps.kilocoach.domain.time

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveCurrentLogicalDateTest {
    private val berlin = ZoneId.of("Europe/Berlin")
    private val dayMillis = 24L * 60 * 60 * 1000

    private fun TestScope.clockFrom(base: Instant) = object : Clock {
        override fun now(): Instant = base.plusMillis(currentTime)
    }

    private fun d(text: String) = LogicalDate.parse(text)

    @Test
    fun `wechselt exakt nach 30 s und danach erst nach 24 h`() = runTest {
        val useCase = ObserveCurrentLogicalDate(clockFrom(Instant.parse("2026-06-10T00:59:30Z")), FixedZoneProvider(berlin))
        val values = mutableListOf<LogicalDate>()
        backgroundScope.launch { useCase().toList(values) }

        runCurrent()
        assertEquals(listOf(d("2026-06-09")), values)

        advanceTimeBy(30_000 - 1)
        runCurrent()
        assertEquals(1, values.size)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf(d("2026-06-09"), d("2026-06-10")), values)

        advanceTimeBy(dayMillis - 1)
        runCurrent()
        assertEquals(2, values.size)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf(d("2026-06-09"), d("2026-06-10"), d("2026-06-11")), values)
    }

    @Test
    fun `Sommerzeittag dauert 23 Stunden`() = runTest {
        val useCase = ObserveCurrentLogicalDate(clockFrom(Instant.parse("2026-03-28T12:00:00Z")), FixedZoneProvider(berlin))
        val values = mutableListOf<LogicalDate>()
        backgroundScope.launch { useCase().toList(values) }

        runCurrent()
        assertEquals(listOf(d("2026-03-28")), values)

        val untilChange = 13L * 60 * 60 * 1000 // 12:00Z bis 01:00Z am Folgetag
        advanceTimeBy(untilChange - 1)
        runCurrent()
        assertEquals(1, values.size)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf(d("2026-03-28"), d("2026-03-29")), values)
    }

    @Test
    fun `Winterzeittag dauert 25 Stunden`() = runTest {
        val useCase = ObserveCurrentLogicalDate(clockFrom(Instant.parse("2026-10-24T12:00:00Z")), FixedZoneProvider(berlin))
        val values = mutableListOf<LogicalDate>()
        backgroundScope.launch { useCase().toList(values) }

        runCurrent()
        val untilChange = 14L * 60 * 60 * 1000 // 12:00Z bis 02:00Z am Folgetag
        advanceTimeBy(untilChange - 1)
        runCurrent()
        assertEquals(listOf(d("2026-10-24")), values)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf(d("2026-10-24"), d("2026-10-25")), values)
    }
}
