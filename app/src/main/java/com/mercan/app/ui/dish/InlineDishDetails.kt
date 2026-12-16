package com.mercan.app.ui.dish

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.mercan.app.R
import com.mercan.app.ui.components.MotionMillis

private val DishWords = Regex("""\S+\s*""")

@Composable
fun InlineDishDetails(dish: DishPresentation, contentColor: Color) {
    val details = rememberDishDescription(dish)
    val turkish = stringResource(R.string.language_tag) == "tr"
    val resolver = LocalContext.current.contentResolver
    val animateText = remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(color = contentColor.copy(alpha = 0.19f))
        if (details == null) {
            Text(
                text = stringResource(R.string.dish_description_pending),
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
            )
        } else {
            if (!turkish) {
                Text(details.enName, style = MaterialTheme.typography.titleSmall, color = contentColor)
            }
            // Reserve the complete sentence's space, so revealing words doesn't reflow the cards.
            // The full annotated text stays available to accessibility from the start.
            val text = details.text(turkish)
            val wordEnds = remember(text) { DishWords.findAll(text).map { it.range.last + 1 }.toList() }
            val progress = remember(text, animateText) { Animatable(if (animateText) 0f else 1f) }
            val wordsVisible by remember(wordEnds, progress) {
                derivedStateOf { (progress.value * wordEnds.size).toInt() }
            }
            val complete by remember(progress) { derivedStateOf { progress.value == 1f } }
            LaunchedEffect(text, animateText) {
                if (animateText) {
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = (wordEnds.size * 62).coerceIn(1_100, 1_950),
                            delayMillis = 100,
                            easing = LinearEasing,
                        ),
                    )
                }
            }
            val stop = if (complete) text.length else wordEnds.getOrNull(wordsVisible - 1) ?: 0
            Text(
                text = remember(text, stop) {
                    buildAnnotatedString {
                        append(text.substring(0, stop))
                        withStyle(SpanStyle(color = Color.Transparent)) { append(text.substring(stop)) }
                    }
                },
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor,
            )
            val url = details.sourceUrl
            val source = details.sourceHost
            if (url != null && source != null) {
                AnimatedVisibility(
                    visible = complete,
                    enter = if (animateText) {
                        expandVertically(tween(MotionMillis)) + fadeIn(tween(MotionMillis))
                    } else EnterTransition.None,
                ) { RecipeSource(url, source) }
            }
        }
    }
}
