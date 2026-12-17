package com.mercan.togu.robot

import java.io.IOException
import java.time.LocalDate
import kotlin.io.path.readText
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DishCatalogueTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun reusesSeedAndSavedDescriptionsAndSkipsEmptyDays() {
        val root = folder.root.toPath()
        val store = MenuStore(root)
        fun save(start: String, vararg names: String) = store.save(
            WeekMenu(start, start, listOf(DayMenu(start, names.map(::Dish)), DayMenu("2026-12-18", emptyList()))),
        )
        save("2026-12-07", "Keşkek")
        save("2026-12-14", "Fırın köfte", "KEŞKEK", "Kaynağı olmayan yeni yemek")
        val lookups = mutableListOf<List<String>>()
        val catalogue = DishCatalogue(root, {
            lookups += it
            readWikidataDishes(response, it)
        }, LocalDate.of(2026, 12, 17))
        catalogue.enrich()
        val path = root.resolve("v1/dish_details.json")
        val first = path.readText()
        val published = Json.decodeFromString<DishDetails>(first)
        assertTrue(published.dishes.any { it.names == listOf("Fırın köfte") })
        assertEquals("https://tr.wikipedia.org/wiki/Ke%C5%9Fkek", published.dishes.single {
            it.names == listOf("KEŞKEK")
        }.source)
        catalogue.enrich()
        assertEquals(listOf(listOf("KEŞKEK", "Kaynağı olmayan yeni yemek")), lookups)
        assertEquals(first, path.readText())

        save("2026-12-21", "Yeni yemek")
        assertThrows(IOException::class.java) {
            DishCatalogue(root, { throw IOException("kaynak kapalı") }).enrich()
        }
        assertEquals(first, path.readText())
        assertTrue(root.resolve("v1/current.json").readText().contains("Yeni yemek"))
    }

    @Test
    fun firstLookupFailureStillPublishesTheVerifiedSeed() {
        val root = folder.root.toPath()
        MenuStore(root).save(WeekMenu("2026-12-14", "2026-12-14", listOf(
            DayMenu("2026-12-14", listOf(Dish("Yeni yemek"))),
        )))
        assertThrows(IOException::class.java) {
            DishCatalogue(root, { throw IOException("kaynak kapalı") }).enrich()
        }
        val published = Json.decodeFromString<DishDetails>(root.resolve("v1/dish_details.json").readText())
        assertTrue(published.dishes.any { "Fırın köfte" in it.names })
        assertTrue(published.uncheckedUntil.isEmpty())
    }

    @Test
    fun requiresAnExactTitleAndFoodDescription() {
        assertTrue(readWikidataDishes(response, listOf("Tavuklu keşkek", "Tokat")).isEmpty())
        val failure = assertThrows(IOException::class.java) {
            readWikidataDishes("""{"error":{"code":"maxlag"}}""", listOf("Keşkek"))
        }
        assertEquals("maxlag", failure.message)
    }

    private val response = """
        {"entities":{
          "Q3668429":{"labels":{"en":{"value":"Kashkak"}},
            "descriptions":{"tr":{"value":"geleneksel yemek"},"en":{"value":"Anatolian meat and grain stew"}},
            "sitelinks":{"trwiki":{"title":"Keşkek"}}},
          "Q100":{"labels":{"en":{"value":"Tokat"}},
            "descriptions":{"tr":{"value":"Türkiye'de bir şehir"},"en":{"value":"city in Turkey"}},
            "sitelinks":{"trwiki":{"title":"Tokat"}}}
        }}
    """.trimIndent()
}
