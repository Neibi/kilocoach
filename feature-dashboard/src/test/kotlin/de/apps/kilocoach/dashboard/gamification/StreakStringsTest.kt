// Diese Testdatei gleicht StreakSituation (Art des Platzhalters) mit src/main/res/values/strings.xml ab, ohne Android-Ressourcen:
// die XML-Datei wird direkt geparst. Sie prüft mindestens eine Variante je Array (Anzahl frei), nur %1$s als Platzhalter, die Tabu-Wörter bei SEHR_GROSSES_DEFIZIT und UNGUELTIG und dass „Serie verloren“ nirgends vorkommt.
// Quelle der Texte ist docs/gamification.md Abschnitt 4; genutzt werden sie von StreakCard.kt.
package de.apps.kilocoach.dashboard.gamification

import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StreakStringsTest {
    private val arrays: Map<String, List<String>> by lazy {
        val file = File("src/main/res/values/strings.xml").takeIf { it.exists() } ?: File("feature-dashboard/src/main/res/values/strings.xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string-array")
        (0 until nodes.length).map { nodes.item(it) as Element }.associate { array ->
            val items = array.getElementsByTagName("item")
            array.getAttribute("name") to (0 until items.length).map { items.item(it).textContent }
        }
    }

    private fun variants(s: StreakSituation) = arrays.getValue("dashboard_streak_${s.key}")

    @Test fun `jede Situation hat ein Array mit mindestens einer Variante`() {
        for (s in StreakSituation.entries) assertTrue(variants(s).isNotEmpty(), s.name)
        assertEquals(StreakSituation.entries.size, arrays.keys.count { it.startsWith("dashboard_streak_") })
        assertEquals(11, StreakSituation.entries.size)
    }

    @Test fun `Indizes sind 0 bis 10 und eindeutig`() {
        assertEquals((0..10).toList(), StreakSituation.entries.map { it.index }.sorted())
    }

    @Test fun `Platzhalter passen zur Situation`() {
        for (s in StreakSituation.entries) {
            val texts = variants(s)
            when (s.arg) {
                StreakArg.NONE -> texts.forEach { assertFalse("%" in it, "${s.name}: $it") }
                // Varianten dürfen die Zahl weglassen; erlaubt ist nur der Platzhalter %1$s, keine weiteren Ziffern.
                else -> texts.forEach {
                    val rest = it.replace("%1\$s", "")
                    assertFalse("%" in rest || Regex("\\d").containsMatchIn(rest), "${s.name}: $it")
                }
            }
        }
    }

    @Test fun `kein Lob und keine Zielwortwahl bei grossem Defizit und ungueltig, nirgends Serie verloren`() {
        val forbidden = listOf("Tagesziel", "Ziel", "stark", "Stark", "Schön", "weiter so", "Weiter so", "Cheatday")
        for (s in listOf(StreakSituation.VERY_LARGE_DEFICIT, StreakSituation.INVALID)) {
            for (text in variants(s)) forbidden.forEach { assertFalse(it in text, "${s.name}: $text") }
        }
        assertTrue(arrays.values.flatten().none { "verloren" in it })
    }
}
