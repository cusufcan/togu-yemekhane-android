package com.mercan.app.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import com.mercan.app.R
import com.mercan.app.domain.DayMenu
import com.mercan.app.domain.plate
import com.mercan.app.ui.dish.DishIconSlot
import com.mercan.app.ui.dish.DishPresentation
import com.mercan.app.ui.dish.DishRole
import com.mercan.app.ui.dish.presentation
import com.mercan.app.ui.theme.LocalSeyirColors

@Composable
fun DayMenuCards(menu: DayMenu, onDish: (DishPresentation) -> Unit) {
    val plate = menu.plate()
    val action = stringResource(R.string.dish_details_action)
    plate.main?.presentation(DishRole.MAIN)?.let { dish -> Hero(dish, menu.calories, action) { onDish(dish) } }
    if (plate.others.isNotEmpty()) Dishes(plate.others.map { it.presentation() }, action, onDish)
    plate.vegetarian.forEach {
        val dish = it.presentation()
        Vegetarian(dish, action) { onDish(dish) }
    }
}

@Composable
private fun Hero(dish: DishPresentation, calories: Int?, action: String, onClick: () -> Unit) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val formats = rememberFormats()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .heightIn(min = 148.dp)
            .clickable(onClickLabel = action, role = Role.Button, onClick = onClick)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DishIconSlot(dish, 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.main_dish), style = MaterialTheme.typography.labelMedium, color = content)
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.headlineLarge.copy(lineBreak = LineBreak.Heading),
                    color = content,
                )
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
}

@Composable
private fun Dishes(dishes: List<DishPresentation>, action: String, onDish: (DishPresentation) -> Unit) = Column(
    modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .padding(vertical = 4.dp),
) {
    dishes.forEachIndexed { index, dish ->
        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(onClickLabel = action, role = Role.Button) { onDish(dish) }
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DishIconSlot(dish, 36.dp)
            Text(dish.name, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun Vegetarian(dish: DishPresentation, action: String, onClick: () -> Unit) {
    val colors = LocalSeyirColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(colors.positiveContainer).heightIn(min = 64.dp)
            .clickable(onClickLabel = action, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DishIconSlot(dish, 36.dp)
        Column {
            Text(
                text = stringResource(R.string.vegetarian_option),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onPositiveContainer,
            )
            Text(
                text = dish.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onPositiveContainer,
            )
        }
    }
}
