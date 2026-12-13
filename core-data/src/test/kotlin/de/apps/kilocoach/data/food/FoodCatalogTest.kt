// Diese Testdatei prüft FoodCatalogSeeder und RoomFoodCatalog (Robolectric, In-Memory-DB) mit einer 6-Zeilen-Fixture-TSV.
// Geprüft werden Befüllen, Idempotenz, Neubefüllung bei neuer Version sowie Suche und Abgleich über die FTS-Tabelle sowie der Gruppenfilter N/P für Getränke (D-106).
// Die Fixture liegt in src/test/resources/food_fixture.tsv.
package de.apps.kilocoach.data.food

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.domain.food.FoodCatalog
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class FoodCatalogTest {
    private lateinit var db: FoodDatabase
    private val open = { javaClass.classLoader!!.getResourceAsStream("food_fixture.tsv")!! }

    @Before fun setUp() {
        db = FoodDatabase.build(ApplicationProvider.getApplicationContext<Context>(), name = null)
    }

    @After fun tearDown() = db.close()

    @Test fun seedsOnceAndOnNewVersion() = runBlocking {
        assertTrue(FoodCatalogSeeder(db, open, 1).seedIfNeeded())
        assertEquals(6, db.foodDao().count())
        assertFalse(FoodCatalogSeeder(db, open, 1).seedIfNeeded())
        assertEquals(6, db.foodDao().count())
        assertTrue(FoodCatalogSeeder(db, open, 2).seedIfNeeded())
        assertEquals(6, db.foodDao().count())
        assertEquals(2, db.foodDao().assetVersion())
    }

    @Test fun searchAndMatch() = runBlocking {
        FoodCatalogSeeder(db, open, 1).seedIfNeeded()
        val catalog = RoomFoodCatalog(db.foodDao())
        assertEquals("Spaghetti, gekocht", catalog.bestMatch("Spaghetti")?.name)
        assertEquals(150.0, catalog.bestMatch("spaghetti gekocht")?.kcalPer100g)
        assertEquals("Käse, Parmesan", catalog.bestMatch("Kaese")?.name)
        assertEquals("Käse, Parmesan", catalog.bestMatch("Käse")?.name)
        assertEquals("Bolognese-Soße", catalog.bestMatch("Bolognese Soße")?.name)
        assertEquals("Rapsöl", catalog.bestMatch("rapsoel")?.name)
        assertNull(catalog.bestMatch("Tofu"))
        assertNull(catalog.bestMatch("\"*"))
        assertEquals(
            listOf("Spaghetti, gekocht", "Spaghetti, roh", "Spaghetti Bolognese, Gericht"),
            catalog.search("spag").map { it.name },
        )
    }

    @Test fun searchFiltersByGroup() = runBlocking {
        val dao = db.foodDao()
        dao.replaceAll(
            listOf(
                FoodItemEntity("P546000", "Eierlikör", "eierlikoer", 294.0),
                FoodItemEntity("N100000", "Eistee", "eistee", 20.0),
                FoodItemEntity("C100000", "Eierkuchen", "eierkuchen", 200.0),
                FoodItemEntity("H100000", "Käse, Gouda", "kaese gouda", 350.0),
            ),
            1,
        )
        val catalog = RoomFoodCatalog(dao)
        val drinks = FoodCatalog.DRINK_GROUPS
        assertEquals(listOf("Eierlikör"), catalog.search("eier", codePrefixes = drinks).map { it.name })
        assertEquals(294.0, catalog.search("Eierlikör", codePrefixes = drinks).single().kcalPer100g)
        assertEquals(listOf("Eierlikör"), catalog.search("eier", codePrefixes = setOf('P')).map { it.name })
        assertEquals(3, catalog.search("ei").size)
        assertEquals(listOf("Eistee", "Eierlikör"), catalog.search("ei", codePrefixes = drinks).map { it.name }.sortedBy { it.length })
        assertTrue(catalog.search("Käse", codePrefixes = drinks).isEmpty())
        assertEquals(1, catalog.search("Käse").size)
    }

    @Test fun searchReturnsMoreThan20AndCapsAt200() = runBlocking {
        val dao = db.foodDao()
        dao.replaceAll((1..205).map { FoodItemEntity("B%06d".format(it), "Brot $it", "brot $it", 250.0) }, 1)
        val catalog = RoomFoodCatalog(dao)
        assertEquals(200, catalog.search("brot").size)
        assertEquals(200, catalog.search("brot", codePrefixes = setOf('B')).size)
        assertEquals(30, catalog.search("brot", limit = 30).size)
        dao.replaceAll((1..45).map { FoodItemEntity("B%06d".format(it), "Brot $it", "brot $it", 250.0) }, 1)
        assertEquals(45, catalog.search("brot").size)
    }
}
