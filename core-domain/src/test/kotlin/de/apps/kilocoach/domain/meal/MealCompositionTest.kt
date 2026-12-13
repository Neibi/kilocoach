// Diese Testdatei prüft MealComposition (D-57, D-58) mit den Fällen T1–T14 aus Aufgabe 25b; nach jeder Operation gilt Σ Gramm = totalGrams.
// Ausgangslage A: Spaghetti 250 g (150), Soße 150 g (110), Parmesan 10 g (390), Öl 10 g (884); G 420, 667 kcal.
package de.apps.kilocoach.domain.meal

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MealCompositionTest {
    private val factors = PortionFactors()
    private val sp = "c0"
    private val sosse = "c1"
    private val parm = "c2"
    private val oel = "c3"

    private val a = MealComposition.fromEstimate(
        MealEstimate(
            "Pasta",
            listOf(
                EstimatedComponent("Spaghetti", 250, 150.0),
                EstimatedComponent("Soße", 150, 110.0),
                EstimatedComponent("Parmesan", 10, 390.0),
                EstimatedComponent("Öl", 10, 884.0),
            ),
        ),
    )

    private fun MealComposition.ok(): MealComposition {
        assertEquals(totalGrams, components.sumOf { it.grams })
        return this
    }

    private fun MealComposition.grams() = components.map { it.grams }

    private fun MealComposition.set(id: String, g: Int) = setComponentGrams(id, g).composition.ok()

    private val t1 get() = a.set(sp, 200)

    @Test fun startState() {
        a.ok()
        assertEquals(420, a.totalGrams)
        assertEquals(667, a.kcal())
        assertTrue(a.canSave)
        assertEquals(PortionChoice.MEDIUM, a.portion)
        assertTrue(a.components.all { !it.locked && it.source == KcalSource.AI })
    }

    @Test fun t1() {
        val r = t1
        assertEquals(listOf(200, 194, 13, 13), r.grams())
        assertTrue(r.components[0].locked)
        assertEquals(420, r.totalGrams)
        assertEquals(679, r.kcal())
    }

    @Test fun t2() {
        assertEquals(220, t1.maxGramsFor(sosse))
        val e = t1.setComponentGrams(sosse, 250)
        assertEquals(220, e.composition.ok().components[1].grams)
        assertEquals(220, e.clampedTo)
        assertNull(t1.setComponentGrams(sosse, 100).clampedTo)
    }

    @Test fun t3() {
        val r = t1.setTotalGrams(520).ok()
        assertEquals(listOf(200, 282, 19, 19), r.grams())
        assertEquals(PortionChoice.ADJUSTED, r.portion)
    }

    @Test fun t4() {
        assertEquals(200, t1.minTotalGrams())
        val r = t1.setTotalGrams(150).ok()
        assertEquals(200, r.totalGrams)
        assertEquals(listOf(200, 0, 0, 0), r.grams())
    }

    @Test fun t5() {
        val r = a.set(sp, 250).set(sosse, 150).set(parm, 10).set(oel, 30)
        assertEquals(440, r.totalGrams)
        assertEquals(listOf(250, 150, 10, 30), r.grams())
        assertEquals(844, r.kcal())
    }

    @Test fun t6() {
        val r = t1.toggleLock(sp)
        assertEquals(t1.grams(), r.grams())
        assertFalse(r.components[0].locked)
        val s = r.set(sosse, 100)
        assertEquals(listOf(283, 100, 19, 18), s.grams())
        assertEquals(420, s.totalGrams)
    }

    @Test fun t7() {
        val added = a.addComponent("Butter", 10, 741.0, KcalSource.USER).ok()
        assertEquals(430, added.totalGrams)
        assertTrue(added.components.last().locked)
        assertEquals(742, added.kcal()) // 667,4 + 74,1 = 741,5
        val removed = added.removeComponent(added.components.last().id).ok()
        assertEquals(420, removed.totalGrams)
        assertEquals(a.grams(), removed.grams())
    }

    @Test fun t7LastComponentCannotBeRemoved() {
        val one = MealComposition.fromEstimate(MealEstimate("X", listOf(EstimatedComponent("a", 100, 100.0))))
        assertEquals(one, one.removeComponent("c0"))
    }

    @Test fun t8() {
        val r = a.applyPortion(PortionChoice.SMALL, factors).ok()
        assertEquals(315, r.totalGrams)
        assertEquals(listOf(188, 113, 7, 7), r.grams())
        assertEquals(495, r.kcal())
        assertEquals(PortionChoice.SMALL, r.portion)
    }

    @Test fun t9() {
        val r = t1.applyPortion(PortionChoice.LARGE, factors).ok()
        assertEquals(525, r.totalGrams)
        assertEquals(listOf(200, 287, 19, 19), r.grams())
    }

    @Test fun t10() {
        val r = t1.setTotalGrams(520).applyPortion(PortionChoice.MEDIUM, factors).ok()
        assertEquals(420, r.totalGrams)
        assertEquals(200, r.components[0].grams)
        assertEquals(PortionChoice.MEDIUM, r.portion)
    }

    @Test fun portionNeverBelowLocked() {
        val r = a.set(sp, 250).set(sosse, 150).applyPortion(PortionChoice.SMALL, factors).ok()
        assertEquals(400, r.totalGrams)
        assertEquals(listOf(250, 150, 0, 0), r.grams())
    }

    @Test fun t11() {
        val r = t1.setTotalGrams(520).toggleLock(oel).addComponent("B", 5, 700.0, KcalSource.USER)
            .applyPortion(PortionChoice.LARGE, factors).reset()
        assertEquals(a, r)
        assertEquals(PortionChoice.MEDIUM, r.portion)
        assertTrue(r.components.none { it.locked })
    }

    @Test fun t12() {
        val r = a.setKcalPer100g(oel, 900.0, KcalSource.USER).ok()
        assertEquals(a.grams(), r.grams())
        assertEquals(669, r.kcal())
        assertEquals(KcalSource.USER, r.components[3].source)
    }

    @Test fun t13() {
        assertTrue(a.totalEditable)
        val all = listOf(sp, sosse, parm, oel).fold(a) { c, id -> c.toggleLock(id) }
        assertFalse(all.totalEditable)
        assertEquals(all, all.setTotalGrams(100))
    }

    @Test fun t14() {
        val f = MealComposition.fromEstimate(MealEstimate("Pizza", emptyList(), 850))
        assertFalse(f.editable)
        assertTrue(f.components.isEmpty())
        assertEquals(638, f.applyPortion(PortionChoice.SMALL, factors).kcal())
        assertEquals(850, f.applyPortion(PortionChoice.MEDIUM, factors).kcal())
        assertEquals(1063, f.applyPortion(PortionChoice.LARGE, factors).kcal())
        assertEquals(f, f.addComponent("x", 1, 1.0, KcalSource.USER))
    }

    @Test fun resolvedReplacesAiComponents() {
        val r = listOf(MealComponent("r0", "Nudeln", 300, 120.0, source = KcalSource.BLS, blsCode = "X1"))
        val c = MealComposition.fromEstimate(MealEstimate("P", listOf(EstimatedComponent("a", 1, 1.0))), r)
        assertEquals(300, c.totalGrams)
        assertEquals(KcalSource.BLS, c.components[0].source)
        assertEquals("c1", c.addComponent("n", 1, 1.0, KcalSource.USER).components[1].id)
    }

    @Test fun setFoodChangesOnlyFood() {
        val r = a.setComponentGrams(sp, 200).composition.setFood(sp, "Spaghetti, gekocht", 158.0, KcalSource.BLS, "B1").ok()
        val c = r.components[0]
        assertEquals(listOf("Spaghetti, gekocht", 158.0, KcalSource.BLS, "B1"), listOf(c.name, c.kcalPer100g, c.source, c.blsCode))
        assertEquals(listOf(200, 194, 13, 13), r.grams())
        assertTrue(c.locked)
        assertEquals(a, a.setFood("zz", "x", 1.0, KcalSource.USER))
    }

    @Test fun componentKcalRounds() {
        assertEquals(375, a.components[0].kcal())
        assertEquals(88, a.components[3].kcal()) // 88,4
    }

    @Test fun canSaveBounds() {
        val zero = MealComposition.fromEstimate(MealEstimate("X", listOf(EstimatedComponent("a", 0, 100.0))))
        assertFalse(zero.canSave)
        val big = MealComposition.fromEstimate(MealEstimate("X", listOf(EstimatedComponent("a", 1000, 501.0))))
        assertFalse(big.canSave)
    }

    // Aufgabe 35 (D-102): Schloss am Gesamtgewicht. Nudeln 200 g (150), Sauce 100 g (80), Käse 50 g (400), G = 350.
    private val n = MealComposition.fromEstimate(
        MealEstimate(
            "Nudeln",
            listOf(EstimatedComponent("Nudeln", 200, 150.0), EstimatedComponent("Sauce", 100, 80.0), EstimatedComponent("Käse", 50, 400.0)),
        ),
    )
    private val nOpen = n.toggleTotalLock()

    @Test fun totalClosedRegression() {
        val r = n.set("c0", 250)
        assertEquals(listOf(250, 67, 33), r.grams())
        assertEquals(350, r.totalGrams)
        assertTrue(r.components[0].locked)
    }

    @Test fun totalClosedClamps() {
        val e = n.toggleLock("c2").setComponentGrams("c0", 400)
        assertEquals(300, e.clampedTo)
        assertEquals(listOf(300, 0, 50), e.composition.ok().grams())
    }

    @Test fun totalOpenSingleChange() {
        val r = nOpen.set("c0", 250)
        assertEquals(listOf(250, 100, 50), r.grams())
        assertEquals(400, r.totalGrams)
        assertTrue(r.components[0].locked)
        assertEquals(655, r.kcal())
        assertTrue(r.totalOpen)
        assertEquals(PortionChoice.ADJUSTED, r.portion)
    }

    @Test fun totalOpenLargeInputNoClamp() {
        val e = nOpen.setComponentGrams("c0", 1000)
        assertEquals(1150, e.composition.totalGrams)
        assertNull(e.clampedTo)
        assertEquals(Int.MAX_VALUE, nOpen.maxGramsFor("c0"))
    }

    @Test fun totalOpenReduce() {
        val r = nOpen.set("c2", 0)
        assertEquals(300, r.totalGrams)
        assertTrue(r.components[2].locked)
    }

    @Test fun totalOpenTwoChanges() {
        val r = nOpen.set("c0", 250).set("c1", 60)
        assertEquals(listOf(250, 60, 50), r.grams())
        assertEquals(360, r.totalGrams)
        assertTrue(r.components[1].locked)
    }

    @Test fun totalOpenDirectTotalLikeR4() {
        val r = nOpen.toggleLock("c0").setTotalGrams(450).ok()
        assertEquals(listOf(200, 167, 83), r.grams())
        assertEquals(450, r.totalGrams)
    }

    @Test fun totalOpenAllLockedNotEditable() {
        val r = nOpen.toggleLock("c0").toggleLock("c1").toggleLock("c2")
        assertFalse(r.totalEditable)
        assertEquals(r, r.setTotalGrams(500))
    }

    @Test fun toggleTotalLockKeepsWeights() {
        val r = n.toggleTotalLock()
        assertTrue(r.totalOpen)
        assertEquals(n.grams(), r.grams())
        assertEquals(n, r.toggleTotalLock())
    }

    @Test fun resetClosesTotalLock() {
        val r = nOpen.set("c0", 250).reset()
        assertFalse(r.totalOpen)
        assertEquals(n.components, r.components)
        assertEquals(350, r.totalGrams)
    }

    @Test fun closingAgainRestoresDistribution() {
        val r = nOpen.set("c0", 250).toggleTotalLock().set("c1", 100)
        assertFalse(r.totalOpen)
        assertEquals(400, r.totalGrams)
        assertEquals(250, r.components[0].grams)
        assertEquals(100, r.components[1].grams)
        assertEquals(50, r.components[2].grams)
    }

    @Test fun addRemoveSameInBothStates() {
        for (c in listOf(n, nOpen)) {
            val added = c.addComponent("Öl", 10, 884.0, KcalSource.USER)
            assertEquals(360, added.totalGrams)
            assertEquals(350, added.removeComponent("c3").totalGrams)
        }
    }

    private val nudeln = MealComposition.empty("Pasta")
        .addComponent("Nudeln", 200, 150.0, KcalSource.USER)
        .addComponent("Sauce", 100, 80.0, KcalSource.USER)
        .addComponent("Käse", 50, 400.0, KcalSource.USER)

    @Test fun emptyIsEditableButNotSavable() {
        val e = MealComposition.empty("Neu")
        assertTrue(e.editable)
        assertEquals(0, e.kcal())
        assertFalse(e.canSave)
        assertEquals(e, e.removeComponent("c0"))
    }

    @Test fun emptyPlusAddComponentIsValid() {
        assertEquals(350, nudeln.ok().totalGrams)
        assertEquals(580, nudeln.kcal())
        assertTrue(nudeln.canSave)
        val one = MealComposition.empty("X").addComponent("Reis", 120, 130.0, KcalSource.USER).ok()
        assertEquals(120, one.totalGrams)
        assertEquals(one, one.removeComponent("c0"))
    }

    @Test fun rebasedResetsLocksPortionAndBaseline() {
        val edited = nudeln.copy(portion = PortionChoice.LARGE, portionFactor = 1.25, totalOpen = true)
            .toggleLock("c0").let { it.copy(components = it.components.map { c -> c.copy(locked = c.id == "c0") }) }
        val r = edited.rebased()
        assertEquals(580, r.kcal())
        assertEquals(350, r.totalGrams)
        assertTrue(r.components.none { it.locked })
        assertEquals(PortionChoice.MEDIUM, r.portion)
        assertEquals(1.0, r.portionFactor)
        assertFalse(r.totalOpen)
        assertEquals(r.components, r.baseline.components)
        assertEquals(350, r.baseline.totalGrams)
        assertEquals(r, r.reset())
    }

    @Test fun rebasedKeepsFallback() {
        val fb = MealComposition.fromEstimate(MealEstimate("Etwas", emptyList(), fallbackKcal = 400))
        assertEquals(fb, fb.rebased())
    }
}
