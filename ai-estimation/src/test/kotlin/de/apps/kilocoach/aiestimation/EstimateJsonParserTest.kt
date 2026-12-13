// Diese Testdatei prüft EstimateJsonParser mit allen Fällen aus Aufgabe 25: Bestandteil-Form (579 kcal), Zahl-Strings, verworfene und
// begrenzte Bestandteile, Summengrenzen, die einfache {name, kcal}-Form und unbrauchbare Texte.
package de.apps.kilocoach.aiestimation

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class EstimateJsonParserTest {
    private val bolognese = """{"name":"Spaghetti Bolognese","components":[{"name":"Spaghetti, gekocht","grams":250,"kcalPer100g":150},{"name":"Bolognese-Soße","grams":150,"kcalPer100g":110},{"name":"Parmesan","grams":10,"kcalPer100g":390}]}"""

    private fun comp(name: String, grams: Any, kcal: Any) = """{"name":"$name","grams":$grams,"kcalPer100g":$kcal}"""
    private fun meal(vararg components: String) = """{"name":"M","components":[${components.joinToString(",")}]}"""

    @Test fun componentForm() {
        val e = assertNotNull(EstimateJsonParser.parse(bolognese))
        assertEquals("Spaghetti Bolognese", e.name)
        assertEquals(3, e.components.size)
        assertEquals(410, e.components.sumOf { it.grams })
        assertEquals(579, e.totalKcal())
        assertNull(e.fallbackKcal)
    }

    @Test fun numberStrings() {
        val e = assertNotNull(EstimateJsonParser.parse(meal(comp("A", "\"250 g\"", "\"150 kcal\""))))
        assertEquals(250, e.components[0].grams)
        assertEquals(150.0, e.components[0].kcalPer100g, 0.0)
    }

    @Test fun invalidComponentIsDropped() {
        val e = assertNotNull(EstimateJsonParser.parse(meal(comp("A", 0, 100), comp("B", 100, 100))))
        assertEquals(listOf("B"), e.components.map { it.name })
    }

    @Test fun capsAtFifteen() {
        val e = assertNotNull(EstimateJsonParser.parse(meal(*Array(16) { comp("K$it", 10, 100) })))
        assertEquals(15, e.components.size)
        assertEquals("K0", e.components.first().name)
        assertEquals("K14", e.components.last().name)
    }

    @Test fun totalLimits() {
        assertNull(EstimateJsonParser.parse(meal(comp("A", 1600, 10), comp("B", 1600, 10))))
        assertNull(EstimateJsonParser.parse(meal(comp("A", 1000, 600), comp("B", 100, 0))))
        assertNull(EstimateJsonParser.parse(meal(comp("A", 0, 100), comp("B", 100, 901))))
    }

    @Test fun fallbackInFence() {
        val e = assertNotNull(EstimateJsonParser.parse("Hier: ```json\n{\"name\":\"Salat\",\"kcal\":\"320 kcal\"}\n```"))
        assertEquals("Salat", e.name)
        assertEquals(320, e.fallbackKcal)
        assertEquals(emptyList(), e.components)
    }

    @Test fun fallbackRoundsAndBounds() {
        assertEquals(250, EstimateJsonParser.parse("""{"name":"Brot","kcal":249.6}""")?.fallbackKcal)
        assertNull(EstimateJsonParser.parse("""{"name":"Sehr groß","kcal":6000}"""))
        assertNull(EstimateJsonParser.parse("""{"name":"X","kcal":-5}"""))
    }

    @Test fun firstObjectWins() {
        val e = assertNotNull(EstimateJsonParser.parse("""{"name":"Erst","kcal":100} und {"name":"Zweit","kcal":200}"""))
        assertEquals("Erst", e.name)
    }

    @Test fun unusable() {
        assertNull(EstimateJsonParser.parse("""{"kcal":300}"""))
        assertNull(EstimateJsonParser.parse("""{"name":"  ","kcal":300}"""))
        assertNull(EstimateJsonParser.parse("kein JSON"))
        assertNull(EstimateJsonParser.parse(""))
        assertNull(EstimateJsonParser.parse("""{"name":"Leer","components":[]}"""))
        assertNull(EstimateJsonParser.parse("""{"name":"Alle ungültig","components":[${comp("A", 0, 1)}]}"""))
    }

    @Test fun textBeforeAndAfter() {
        assertNotNull(EstimateJsonParser.parse("Ergebnis: $bolognese Guten Appetit {"))
    }
}
