package com.mercan.app.ui.dish

import com.mercan.app.R
import com.mercan.app.domain.DishDescription
import com.mercan.app.domain.dishKey
import com.mercan.app.domain.parseDishDescriptions
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DishPresentationTest {
    @Test
    fun liveDescriptionsUseTheArchiveNameAndIgnoreLookupMetadata() {
        val descriptions = parseDishDescriptions("""
            {"schemaVersion":1,"uncheckedUntil":{"yeni yemek":"2027-01-17"},"dishes":[
              {"names":["Keşkek"],"enName":"Kashkak","tr":"Geleneksel yemek",
               "en":"Meat and grain stew","source":"https://tr.wikipedia.org/wiki/Ke%C5%9Fkek"}]}
        """.trimIndent())
        assertEquals("Meat and grain stew", descriptions.getValue(dishKey("KEŞKEK")).text(false))
        assertEquals("tr.wikipedia.org", descriptions.getValue(dishKey("KEŞKEK")).sourceHost)
    }

    @Test
    fun normalizesKnownNamesAndTheirVariants() {
        assertEquals(R.drawable.dish_hasanpasa, dishIcon(DishPresentation("PÜRELİ HASANPAŞA KÖFTE")))
        assertEquals(R.drawable.dish_ezo, dishIcon(DishPresentation("Ezogelin  çorba")))
        assertEquals(R.drawable.dish_pirinc, dishIcon(DishPresentation("Pirinç pilavı")))
        assertEquals(R.drawable.dish_mercimek, dishIcon(DishPresentation("Mercimek �orba")))
    }

    @Test
    fun choosesFamilyOrRoleForAnUnseenDish() {
        assertEquals(R.drawable.dish_corba, dishIcon(DishPresentation("Köz biber çorbası", DishRole.MAIN)))
        assertEquals(R.drawable.dish_muzlu, dishIcon(DishPresentation("Muzlu puding")))
        assertEquals(R.drawable.dish_ana, dishIcon(DishPresentation("Fırında özel yemek", DishRole.MAIN)))
        assertEquals(R.drawable.dish_vejetaryen, dishIcon(DishPresentation("Sebze bohçası", DishRole.VEGETARIAN)))
        assertEquals(R.drawable.dish_yan, dishIcon(DishPresentation("Elma dilimleri")))
        assertEquals(R.drawable.dish_tatli, dishIcon(DishPresentation("İncir tatlısı")))
    }

    @Test
    fun bundledDescriptionsSupportBothLanguagesAndAliases() {
        val definitions = parseDishDescriptions(File("src/main/res/raw/dish_details.json").readText())
        val dish = definitions.getValue(dishKey("Hasanpaşa köfte"))
        assertEquals(dish, definitions[dishKey("Püreli Hasanpaşa köfte")])
        assertTrue(dish.text(turkish = true).contains("patates püresi"))
        assertTrue(dish.text(turkish = false).contains("mashed potato"))
        assertEquals("yemek.com", dish.sourceHost)
        assertNotNull(dish.sourceUrl)
        assertNull(definitions[dishKey("Köz biber çorbası")])
    }

    @Test
    fun refusesNonHttpsRecipeLinks() {
        val details = DishDescription(listOf("Pilav"), "Rice", "Pilav", "Rice", "http://example.com")
        assertNull(details.sourceUrl)
        assertNull(details.sourceHost)
    }
}
