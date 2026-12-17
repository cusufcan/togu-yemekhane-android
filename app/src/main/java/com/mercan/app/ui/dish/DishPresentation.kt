package com.mercan.app.ui.dish

import androidx.annotation.DrawableRes
import com.mercan.app.R
import com.mercan.app.domain.Dish
import com.mercan.app.domain.dishKey

private val SoupName = Regex("""\bcorba(si)?$""")
private val MeatballName = Regex("""\bkofte(si)?$""")
private val PuddingName = Regex("""\bpuding(i)?$""")
private val DessertName = Regex("""\b(tatli(si)?|helva(si)?|muhallebi(si)?)$""")
private val PilafName = Regex("""\bpilav(i)?$""")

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
