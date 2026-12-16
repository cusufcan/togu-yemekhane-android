package com.mercan.app.ui.dish

import androidx.annotation.DrawableRes
import com.mercan.app.R
import com.mercan.app.domain.Dish
import com.mercan.app.domain.folded
import java.net.URI
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val DishWordSeparator = Regex("[^a-z0-9]+")
private val SoupName = Regex("""\bcorba(si)?$""")
private val MeatballName = Regex("""\bkofte(si)?$""")
private val PuddingName = Regex("""\bpuding(i)?$""")
private val DessertName = Regex("""\b(tatli(si)?|helva(si)?|muhallebi(si)?)$""")
private val PilafName = Regex("""\bpilav(i)?$""")

internal fun dishKey(name: String) = name.folded().replace(DishWordSeparator, " ").trim()

enum class DishRole { MAIN, SIDE, VEGETARIAN }

data class DishPresentation(val name: String, val role: DishRole = DishRole.SIDE)

fun Dish.presentation(role: DishRole = if (vegetarian) DishRole.VEGETARIAN else DishRole.SIDE) =
    DishPresentation(name, role)

@DrawableRes
fun dishIcon(dish: DishPresentation): Int {
    val key = dishKey(dish.name)
    DishIconIds[key]?.let { return it }
    val words = key.split(' ')
    return when {
        SoupName.containsMatchIn(key) -> R.drawable.dish_corba
        PuddingName.containsMatchIn(key) -> when {
            "muzlu" in words -> R.drawable.dish_muzlu
            "cikolatali" in words || "kakaolu" in words -> R.drawable.dish_cikolata
            else -> R.drawable.dish_puding
        }
        MeatballName.containsMatchIn(key) -> if ("hasanpasa" in words) R.drawable.dish_hasanpasa else R.drawable.dish_kofte
        PilafName.containsMatchIn(key) && "bulgur" in words -> R.drawable.dish_bulgur
        PilafName.containsMatchIn(key) && "pirinc" in words -> R.drawable.dish_pirinc
        key.endsWith("makarna") || key.endsWith("makarnasi") -> R.drawable.dish_makarna
        DessertName.containsMatchIn(key) -> R.drawable.dish_tatli
        dish.role == DishRole.VEGETARIAN -> R.drawable.dish_vejetaryen
        dish.role == DishRole.MAIN -> R.drawable.dish_ana
        else -> R.drawable.dish_yan
    }
}

@Serializable
internal data class DishDescription(
    val names: List<String>,
    val enName: String,
    val tr: String,
    val en: String,
    val source: String,
) {
    fun text(turkish: Boolean) = if (turkish) tr else en

    private val website: URI?
        get() = runCatching { URI(source) }.getOrNull()?.takeIf {
            it.scheme == "https" && it.host != null && it.userInfo == null
        }

    val sourceUrl: String? get() = website?.toASCIIString()
    val sourceHost: String? get() = website?.host?.removePrefix("www.")
}

@Serializable
private data class BundledDishDescriptions(
    val schemaVersion: Int,
    val dishes: List<DishDescription>,
)

internal fun parseDishDescriptions(text: String): Map<String, DishDescription> {
    val catalogue = Json.decodeFromString<BundledDishDescriptions>(text)
    if (catalogue.schemaVersion != 1) return emptyMap()
    return catalogue.dishes.flatMap { item -> item.names.map { dishKey(it) to item } }.toMap()
}
