// Diese Testdatei prüft Distribution.largestRemainder (R8): exakte Summe, Gleichstand nach Listenreihenfolge, alle Gewichte 0.
package de.apps.kilocoach.domain.meal

import kotlin.test.Test
import kotlin.test.assertEquals

class DistributionTest {
    @Test fun tieGoesToListOrder() = assertEquals(listOf(4, 3, 3), Distribution.largestRemainder(10, listOf(1, 1, 1)))

    @Test fun zeroTotal() = assertEquals(listOf(0, 0), Distribution.largestRemainder(0, listOf(5, 5)))

    @Test fun allZeroWeightsSplitEqually() = assertEquals(listOf(3, 3, 3), Distribution.largestRemainder(9, listOf(0, 0, 0)))

    @Test fun allZeroWeightsRemainderByOrder() = assertEquals(listOf(4, 3), Distribution.largestRemainder(7, listOf(0, 0)))

    @Test fun proportional() = assertEquals(listOf(194, 13, 13), Distribution.largestRemainder(220, listOf(150, 10, 10)))

    @Test fun emptyWeights() = assertEquals(emptyList<Int>(), Distribution.largestRemainder(5, emptyList()))
}
