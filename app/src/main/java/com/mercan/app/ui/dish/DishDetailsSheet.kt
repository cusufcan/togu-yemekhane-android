package com.mercan.app.ui.dish

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mercan.app.R
import com.mercan.app.domain.DishDescription
import com.mercan.app.domain.dishKey
import com.mercan.app.ui.components.SeyirIcon
import com.mercan.app.ui.theme.LocalSeyirColors

/** Decorations and text share the same x-axis across the daily cards. */
@Composable
fun DishIcon(dish: DishPresentation, size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(dishIcon(dish)), contentDescription = null, modifier = modifier.size(size))
}

@Composable
fun DishIconSlot(dish: DishPresentation, size: Dp) {
    Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) { DishIcon(dish, size) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
fun DishDescriptionContent(dish: DishPresentation) {
    val details = dishDescription(dish)
    val turkish = stringResource(R.string.language_tag) == "tr"
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DishIcon(dish, 64.dp)
        Column {
            Text(
                text = dish.name,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            if (!turkish && details != null) {
                Text(details.enName, style = MaterialTheme.typography.bodyMedium)
            }
            if (dish.role == DishRole.VEGETARIAN) {
                val tint = LocalSeyirColors.current.onPositiveContainer
                Row(
                    modifier = Modifier.padding(top = 4.dp)
                        .background(LocalSeyirColors.current.positiveContainer, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SeyirIcon(R.drawable.ic_seyir_leaf, size = 16.dp, tint = tint)
                    Text(
                        stringResource(R.string.vegetarian_option),
                        style = MaterialTheme.typography.bodySmall,
                        color = tint,
                    )
                }
            }
        }
    }
    Text(
        text = details?.text(turkish) ?: stringResource(R.string.dish_description_pending),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (details != null) {
        val url = details.sourceUrl
        val host = details.sourceHost
        if (url != null && host != null) RecipeSource(url, host)
    }
}

@Composable
internal fun dishDescription(dish: DishPresentation): DishDescription? =
    LocalDishDescriptions.current[dishKey(dish.name)]

internal val LocalDishDescriptions = staticCompositionLocalOf<Map<String, DishDescription>> { emptyMap() }

@Composable
internal fun RecipeSource(url: String, source: String) {
    val scheme = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val error = stringResource(R.string.dish_source_failed)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clip(RoundedCornerShape(20.dp)).background(scheme.surfaceContainer)
            .clickable(role = Role.Button) {
                try {
                    uriHandler.openUri(url)
                } catch (_: IllegalArgumentException) {
                    Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SeyirIcon(R.drawable.ic_seyir_camera, tint = scheme.primary)
        Column(Modifier.weight(1f)) {
            val label = if (source == "yemek.com") R.string.dish_recipe_and_photos else R.string.dish_source
            Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
            Text(source, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        SeyirIcon(R.drawable.ic_seyir_next, tint = scheme.onSurfaceVariant)
    }
}
