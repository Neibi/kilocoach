// Diese Testdatei prüft den CompositionCodec (D-90): Rundreise einer vollständigen Komposition und tolerantes Verhalten bei kaputtem JSON.
// Getestet wird codec/CompositionCodec.kt; die Komposition entsteht über MealComposition.fromEstimate und ihre Operationen aus core-domain.
package de.apps.kilocoach.data.codec

import de.apps.kilocoach.domain.meal.EstimatedComponent
import de.apps.kilocoach.domain.meal.KcalSource
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.meal.MealEstimate
import de.apps.kilocoach.domain.meal.PortionChoice
import de.apps.kilocoach.domain.meal.PortionFactors
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CompositionCodecTest {
    private val base = MealComposition.fromEstimate(
        MealEstimate("Pasta", listOf(EstimatedComponent("Spaghetti", 250, 150.0), EstimatedComponent("Soße", 150, 110.5))),
    )

    /** Gesperrt, USER/BLS, blsCode, ADJUSTED und ein neuer Bestandteil (Id-Zähler). */
    private val edited = base.setFood("c1", "Tomatensoße", 40.0, KcalSource.BLS, "G123456")
        .setComponentGrams("c0", 200).composition
        .addComponent("Käse", 20, 400.0, KcalSource.USER)
        .setTotalGrams(450)

    @Test fun roundtripKeepsEveryField() {
        assertEquals(PortionChoice.ADJUSTED, edited.portion)
        assertEquals(edited, CompositionCodec.decode(CompositionCodec.encode(edited)))
        assertEquals(edited, CompositionCodec.fromJson(CompositionCodec.toJson(edited)))
    }

    @Test fun totalOpenIsNotPersisted() {
        val open = edited.toggleTotalLock()
        assertEquals(true, open.totalOpen)
        assertEquals(false, CompositionCodec.decode(CompositionCodec.encode(open))!!.totalOpen)
    }

    @Test fun roundtripKeepsFallbackAndPortion() {
        val fb = MealComposition.fromEstimate(MealEstimate("Etwas", emptyList(), fallbackKcal = 400)).applyPortion(PortionChoice.LARGE, PortionFactors())
        assertEquals(fb, CompositionCodec.decode(CompositionCodec.encode(fb)))
    }

    @Test fun resetAfterDecodeRestoresBaseline() {
        val back = CompositionCodec.decode(CompositionCodec.encode(edited))!!
        assertEquals(base.components, back.reset().components)
    }

    @Test fun brokenJsonIsNull() {
        assertNull(CompositionCodec.decode(null))
        assertNull(CompositionCodec.decode(""))
        assertNull(CompositionCodec.decode("{kaputt"))
        assertNull(CompositionCodec.decode("{\"name\":\"x\"}"))
        assertNull(CompositionCodec.decode(CompositionCodec.encode(base).replace("\"AI\"", "\"XYZ\"")))
        assertNull(CompositionCodec.fromJson(null))
    }
}
