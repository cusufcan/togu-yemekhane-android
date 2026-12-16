package com.mercan.app.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mercan.app.R
import com.mercan.app.domain.MenuState
import com.mercan.app.domain.shownDates
import com.mercan.app.ui.MenuUi
import com.mercan.app.ui.MenuViewModel
import com.mercan.app.ui.components.DayMenuCards
import com.mercan.app.ui.components.DaySelector
import com.mercan.app.ui.components.EmptyState
import com.mercan.app.ui.components.FirstError
import com.mercan.app.ui.components.FreshLine
import com.mercan.app.ui.components.MotionMillis
import com.mercan.app.ui.components.RefreshButton
import com.mercan.app.ui.components.SeyirScreen
import com.mercan.app.ui.components.Skeleton
import com.mercan.app.ui.components.StaleCard
import com.mercan.app.ui.components.TonalButton
import com.mercan.app.ui.components.WeekRows
import com.mercan.app.ui.components.rememberFormats
import com.mercan.app.ui.dish.DishDescriptionContent
import com.mercan.app.ui.dish.DishPresentation
import com.mercan.app.ui.dish.DishSheet
import java.time.LocalDate

@Composable
fun TodayScreen(
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onOpenWeek: () -> Unit,
    widgetHint: @Composable () -> Unit,
    viewModel: MenuViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    ui?.let { TodayContent(it, onRefresh, onRetry, onOpenWeek, widgetHint, viewModel::select) }
}

@Composable
private fun TodayContent(
    ui: MenuUi,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onOpenWeek: () -> Unit,
    widgetHint: @Composable () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val formats = rememberFormats()
    val refresh = @Composable { RefreshButton(ui.refresh.running, onRefresh) }
    val today = stringResource(R.string.tab_today)
    val todayDate = formats.day(ui.today)
    when (val menu = ui.menu) {
        is MenuState.Nothing -> {
            val failed = menu.failed && !ui.refresh.running
            SeyirScreen(today, todayDate, centered = failed) {
                if (failed) FirstError(onRetry) else Skeleton()
            }
        }

        is MenuState.Weekend -> SeyirScreen(today, todayDate, actions = { refresh() }, centered = true) {
            EmptyState(
                glyph = R.drawable.ic_seyir_today,
                title = stringResource(R.string.weekend_title),
                body = stringResource(R.string.weekend_body),
            ) { TonalButton(stringResource(R.string.weekend_action), onOpenWeek) }
        }

        is MenuState.Stale -> SeyirScreen(today, todayDate, actions = { refresh() }) {
            StaleCard(
                title = stringResource(
                    if (menu.notPublished) R.string.stale_pending_title else R.string.stale_offline_title,
                ),
                body = stringResource(
                    if (menu.notPublished) R.string.stale_pending_body else R.string.stale_offline_body,
                ) + " " + stringResource(
                    if (menu.fromLastWeek) R.string.stale_below_last_week else R.string.stale_below_older,
                ),
            )
            Text(
                text = stringResource(R.string.last_downloaded, formats.range(menu.lastWeek)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, end = 4.dp),
            )
            WeekRows(menu.lastWeek)
        }

        is MenuState.Current -> {
            var selectedDish by remember(ui.day) { mutableStateOf<DishPresentation?>(null) }
            val isToday = ui.day == ui.today
            val title = if (isToday) today else formats.weekday(ui.day)
            val subtitle = if (isToday) todayDate else formats.dayMonth(ui.day)
            if (isToday && menu.week.menuOn(ui.day) == null) {
                SeyirScreen(title, subtitle, actions = { refresh() }, centered = true) {
                    EmptyState(
                        glyph = R.drawable.ic_seyir_today,
                        title = stringResource(R.string.no_menu_today_title),
                        body = stringResource(R.string.no_menu_today_body),
                    ) { TonalButton(stringResource(R.string.no_menu_today_action), onOpenWeek) }
                }
            } else {
                SeyirScreen(title, subtitle, actions = { refresh() }) {
                    DaySelector(menu.week.shownDates(), ui.day, ui.today, onSelect)
                    AnimatedContent(
                        targetState = ui.day,
                        transitionSpec = { fadeIn(tween(MotionMillis)) togetherWith fadeOut(tween(MotionMillis)) },
                        label = "menu",
                    ) { day ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val dayMenu = menu.week.menuOn(day)
                            if (dayMenu == null) {
                                EmptyState(
                                    glyph = R.drawable.ic_seyir_today,
                                    title = stringResource(R.string.no_menu_day_title),
                                    body = stringResource(R.string.no_menu_day_body),
                                    modifier = Modifier.padding(top = 36.dp, bottom = 24.dp),
                                )
                            } else {
                                DayMenuCards(dayMenu) { selectedDish = it }
                            }
                        }
                    }
                    FreshLine(ui.refresh.lastSuccess, ui.today)
                    if (isToday) widgetHint()
                }
            }
            selectedDish?.let { dish ->
                DishSheet(onDismiss = { selectedDish = null }) { DishDescriptionContent(dish) }
            }
        }
    }
}
