// Diese Testdatei prüft die Reiter des Mahlzeiten-Tabs (D-101): InputMode enthält genau Manuell, Liste, Foto, Getränke, und initialMode übernimmt den Modus der IntakeRoute.
// Die Route selbst wird in IntakeGraph an IntakeScreen gereicht; hier wird nur die reine Logik getestet.
package de.apps.kilocoach.intake

import org.junit.Test
import kotlin.test.assertEquals

class InputModeTest {
    @Test fun hasExactlyFourModes() {
        assertEquals(listOf(InputMode.MANUAL, InputMode.LIST, InputMode.PHOTO, InputMode.DRINKS), InputMode.entries)
    }

    @Test fun initialModeFollowsRoute() {
        assertEquals(InputMode.MANUAL, initialMode(IntakeRoute().mode))
        assertEquals(InputMode.DRINKS, initialMode(IntakeRoute("2026-06-08", InputMode.DRINKS).mode))
    }
}
