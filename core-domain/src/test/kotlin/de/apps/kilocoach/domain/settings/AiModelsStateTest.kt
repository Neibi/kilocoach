// Diese Testdatei prüft die Listenregeln der Modellliste (AiModelsState): Startliste, Duplikate, getrimmte und leere IDs,
// Löschen des aktiven und des letzten Eintrags sowie Aktiv-Wahl
// sowie die Sonderregeln für den festen Nano-Eintrag.
package de.apps.kilocoach.domain.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AiModelsStateTest {
    private val or = AiModelConfig(AiProvider.OPENROUTER, DEFAULT_OPENROUTER_MODEL)
    private val gem = AiModelConfig(AiProvider.GEMINI, DEFAULT_GEMINI_MODEL)
    private val start = AiModelsState.DEFAULT

    @Test fun defaultListHasBothProvidersAndFirstActive() {
        assertEquals(listOf(or, gem), start.models)
        assertEquals(or, start.active)
    }

    @Test fun addTrimsAndIgnoresDuplicatesAndBlank() {
        val added = start.withAdded(AiModelConfig(AiProvider.GEMINI, "  gemini-x  "))!!
        assertEquals(3, added.models.size)
        assertEquals("gemini-x", added.models.last().modelId)
        assertNull(added.withAdded(AiModelConfig(AiProvider.GEMINI, "gemini-x")))
        assertNull(start.withAdded(AiModelConfig(AiProvider.GEMINI, "   ")))
        assertNull(start.withAdded(or))
        // gleiche ID bei anderem Anbieter ist kein Duplikat
        assertEquals(3, start.withAdded(AiModelConfig(AiProvider.GEMINI, DEFAULT_OPENROUTER_MODEL))!!.models.size)
    }

    @Test fun removeActiveMakesFirstActive() {
        val s = start.withActive(gem)!!.withRemoved(gem)!!
        assertEquals(listOf(or), s.models)
        assertEquals(or, s.active)
        val s2 = start.withRemoved(or)!!
        assertEquals(gem, s2.active)
    }

    @Test fun removeInactiveKeepsActive() {
        assertEquals(or, start.withRemoved(gem)!!.active)
    }

    @Test fun lastEntryCannotBeRemoved() {
        assertNull(start.withRemoved(gem)!!.withRemoved(or))
    }

    @Test fun setActiveIgnoresUnknown() {
        assertEquals(gem, start.withActive(gem)!!.active)
        assertNull(start.withActive(AiModelConfig(AiProvider.GEMINI, "x")))
    }

    @Test fun nanoIsSelectableLastButNeverStoredOrRemovable() {
        assertEquals(listOf(or, gem, NANO_MODEL), start.selectable)
        assertNull(start.withAdded(NANO_MODEL))
        assertNull(start.withAdded(AiModelConfig(AiProvider.NANO, "x")))
        assertNull(start.withRemoved(NANO_MODEL))
        val nano = start.withActive(NANO_MODEL)!!
        assertEquals(NANO_MODEL, nano.active)
        assertEquals(start.models, nano.models)
        assertEquals(NANO_MODEL, nano.withRemoved(gem)!!.active)
    }
}
