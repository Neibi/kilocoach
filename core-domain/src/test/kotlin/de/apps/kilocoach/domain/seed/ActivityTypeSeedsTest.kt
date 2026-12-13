// Diese Testdatei prüft die Start-Aktivitätstypen aus ActivityTypeSeeds (D-113): drei Seeds mit eindeutigen Namen und Ids,
// „Radfahren 20 km/h“ mit MET 8, keine gesperrten Typen und MET-Werte mindestens 1.
package de.apps.kilocoach.domain.seed

import de.apps.kilocoach.domain.activity.ActivityEnergy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ActivityTypeSeedsTest {
    private val all = ActivityTypeSeeds.ALL

    @Test fun `Namen und Ids eindeutig, drei Seeds`() {
        assertEquals(listOf("Gehen", "Joggen", "Radfahren 20 km/h"), all.map { it.name })
        assertEquals(3, all.map { it.id }.toSet().size)
    }

    @Test fun `Rad ist MET 8 mit unveraenderter Seed-Id`() {
        assertEquals(8.0, ActivityTypeSeeds.CYCLING.met)
        assertEquals("6f1a0c1e-0003-4a14-9b00-000000000003", ActivityTypeSeeds.CYCLING.id)
    }

    @Test fun `kein Seed ist gesperrt`() {
        all.forEach { assertTrue(!ActivityEnergy.isEntryBlocked(it)) }
    }

    @Test fun `MET mindestens 1`() {
        all.mapNotNull { it.met }.forEach { assertTrue(it >= 1.0) }
        assertEquals(listOf(3.8, 7.5, 8.0), all.mapNotNull { it.met })
    }
}
