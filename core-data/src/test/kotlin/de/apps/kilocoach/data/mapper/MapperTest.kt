// Diese Datei prüft, dass jedes Domain-Modell toEntity().toDomain() unverändert übersteht, mit gesetzten und leeren nullbaren Feldern.
// Die Beispielobjekte kommen aus TestData.kt, die Mapper aus data/mapper/Mappers.kt.
// Herkunft und Favorit eines Gerichts (D-113) laufen mit. Der Test läuft ohne Datenbank als reiner JVM-Test.
package de.apps.kilocoach.data.mapper

import de.apps.kilocoach.data.activityFull
import de.apps.kilocoach.data.activitySparse
import de.apps.kilocoach.data.activityTypeFull
import de.apps.kilocoach.data.activityTypeSparse
import de.apps.kilocoach.data.dayFull
import de.apps.kilocoach.data.daySparse
import de.apps.kilocoach.data.dishFull
import de.apps.kilocoach.domain.meal.KcalSource
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.data.dishSparse
import de.apps.kilocoach.data.drinkType
import de.apps.kilocoach.data.intakeFull
import de.apps.kilocoach.data.intakeSparse
import de.apps.kilocoach.data.period
import de.apps.kilocoach.data.profileFull
import de.apps.kilocoach.data.weightFull
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MapperTest {
    @Test fun profile() = assertEquals(profileFull, profileFull.toEntity().toDomain())
    @Test fun weight() = assertEquals(weightFull, weightFull.toEntity().toDomain())
    @Test fun intake() {
        assertEquals(intakeFull, intakeFull.toEntity().toDomain())
        assertEquals(intakeSparse, intakeSparse.toEntity().toDomain())
    }
    @Test fun dish() {
        assertEquals(dishFull, dishFull.toEntity().toDomain())
        assertEquals(dishSparse, dishSparse.toEntity().toDomain())
        val withComp = dishFull.copy(composition = MealComposition.empty("Pasta").addComponent("Nudeln", 200, 150.0, KcalSource.USER))
        assertEquals(withComp, withComp.toEntity().toDomain())
        assertNull(dishFull.toEntity().composition)
        val flagged = dishFull.copy(origin = de.apps.kilocoach.domain.model.DishOrigin.BARCODE, favorite = true)
        assertEquals(flagged, flagged.toEntity().toDomain())
    }
    @Test fun drinkType() = assertEquals(drinkType, drinkType.toEntity().toDomain())
    @Test fun activityType() {
        assertEquals(activityTypeFull, activityTypeFull.toEntity().toDomain())
        assertEquals(activityTypeSparse, activityTypeSparse.toEntity().toDomain())
    }
    @Test fun activityEntry() {
        assertEquals(activityFull, activityFull.toEntity().toDomain())
        assertEquals(activitySparse, activitySparse.toEntity().toDomain())
    }
    @Test fun dayRecord() {
        assertEquals(dayFull, dayFull.toEntity().toDomain())
        assertEquals(daySparse, daySparse.toEntity().toDomain())
    }
    @Test fun settingsPeriod() = assertEquals(period, period.toEntity().toDomain())
}
