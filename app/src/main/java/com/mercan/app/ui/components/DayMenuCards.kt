package com.mercan.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import com.mercan.app.R
import com.mercan.app.domain.DayMenu
import com.mercan.app.domain.plate
import com.mercan.app.ui.dish.DishIconSlot
import com.mercan.app.ui.dish.DishPresentation
import com.mercan.app.ui.dish.DishRole
import com.mercan.app.ui.dish.InlineDishDetails
import com.mercan.app.ui.dish.presentation
import com.mercan.app.ui.theme.LocalSeyirColors

private val DishHorizontalPadding = 20.dp
private val DishIconGap = 12.dp
private val DishTextInset = 48.dp + DishIconGap

@Composable
fun DayMenuCards(menu: DayMenu, onDish: ((DishPresentation) -> Unit)? = null) {
    val plate = menu.plate()
    var current by rememberSaveable(menu.date.toString()) { mutableStateOf<String?>(null) }

    @Composable
    fun interaction(dish: DishPresentation, index: Int): DishInteraction {
        val key = "${dish.role}:$index:${dish.name}"
        val expanded = onDish == null && current == key
        return DishInteraction(
            expands = onDish == null,
            expanded = expanded,
            action = stringResource(if (expanded) R.string.dish_hide_details_action else R.string.dish_details_action),
            onClick = {
                if (onDish != null) onDish(dish)
                else current = if (expanded) null else key
            },
        )
    }

    plate.main?.presentation(DishRole.MAIN)?.let { dish -> Hero(dish, menu.calories, interaction(dish, 0)) }
    if (plate.others.isNotEmpty()) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer).padding(vertical = 4.dp),
        ) {
            plate.others.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(
                    Modifier.padding(horizontal = DishHorizontalPadding),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                val dish = item.presentation()
                DishRow(dish, interaction(dish, index), vegetarian = false)
            }
        }
    }
    plate.vegetarian.forEachIndexed { index, item ->
        val dish = item.presentation()
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(LocalSeyirColors.current.positiveContainer),
        ) {
            DishRow(dish, interaction(dish, index), vegetarian = true)
        }
    }
}

private data class DishInteraction(
    val expands: Boolean,
    val expanded: Boolean,
    val action: String,
    val onClick: () -> Unit,
)

@Composable
private fun Modifier.dishAction(interaction: DishInteraction): Modifier {
    val state = if (interaction.expands) {
        stringResource(if (interaction.expanded) R.string.dish_expanded else R.string.dish_collapsed)
    } else null
    return this
        .then(if (state == null) Modifier else Modifier.semantics { stateDescription = state })
        .clickable(onClickLabel = interaction.action, role = Role.Button, onClick = interaction.onClick)
}

@Composable
private fun DishChevron(interaction: DishInteraction, tint: Color) {
    if (!interaction.expands) return
    val rotation by animateFloatAsState(
        targetValue = if (interaction.expanded) -90f else 90f,
        animationSpec = tween(MotionMillis),
        label = "dishExpansionChevron",
    )
    SeyirIcon(R.drawable.ic_seyir_next, modifier = Modifier.rotate(rotation), size = 16.dp, tint = tint)
}

@Composable
private fun Hero(dish: DishPresentation, calories: Int?, interaction: DishInteraction) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val formats = rememberFormats()
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 148.dp).dishAction(interaction)
                .padding(DishHorizontalPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.main_dish),
                    modifier = Modifier.padding(start = DishTextInset),
                    style = MaterialTheme.typography.labelMedium,
                    color = content,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DishIconGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DishIconSlot(dish, 48.dp)
                    Text(
                        text = dish.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineLarge.copy(lineBreak = LineBreak.Heading),
                        color = content,
                    )
                    DishChevron(interaction, content)
                }
            }
            if (calories != null) {
                Text(
                    text = stringResource(R.string.menu_total, formats.number(calories)),
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = content,
                )
            }
        }
        ExpandedDish(dish, interaction, content)
    }
}

@Composable
private fun DishRow(dish: DishPresentation, interaction: DishInteraction, vegetarian: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val nameColor = if (vegetarian) LocalSeyirColors.current.onPositiveContainer else scheme.onSurface
    val detailColor = if (vegetarian) nameColor else scheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = if (vegetarian) 64.dp else 48.dp)
            .dishAction(interaction)
            .padding(horizontal = DishHorizontalPadding, vertical = if (vegetarian) 12.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(DishIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DishIconSlot(dish, 36.dp)
        Column(Modifier.weight(1f)) {
            if (vegetarian) Text(
                stringResource(R.string.vegetarian_option),
                style = MaterialTheme.typography.bodySmall,
                color = nameColor,
            )
            Text(
                text = dish.name,
                style = if (vegetarian) {
                    MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                } else MaterialTheme.typography.bodyLarge,
                color = nameColor,
            )
        }
        DishChevron(interaction, detailColor)
    }
    ExpandedDish(dish, interaction, detailColor)
}

@Composable
private fun ExpandedDish(dish: DishPresentation, interaction: DishInteraction, contentColor: Color) {
    if (!interaction.expands) return
    AnimatedVisibility(
        visible = interaction.expanded,
        enter = expandVertically(tween(MotionMillis)) + fadeIn(tween(MotionMillis)),
        exit = shrinkVertically(tween(MotionMillis)) + fadeOut(tween(MotionMillis)),
    ) { InlineDishDetails(dish, contentColor) }
}
