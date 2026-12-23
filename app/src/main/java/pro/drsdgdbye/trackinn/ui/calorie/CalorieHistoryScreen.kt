package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.usecase.CalorieHistory
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod
import pro.drsdgdbye.trackinn.ui.stats.*
import pro.drsdgdbye.trackinn.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalorieHistoryScreen(onBack: () -> Unit, viewModel: CalorieHistoryViewModel) {
    val state by viewModel.history.collectAsState()
    val filter by viewModel.dateFilter.collectAsState()
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.calorie_history)) },
            navigationIcon = {
                IconButton(onBack, Modifier.testTag("calorie.history.back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
            }
        )
    }) { padding ->
        val history = state ?: return@Scaffold
        val stats = history.dashboard
        LazyColumn(Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = PageInset, vertical = CardGap),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                PeriodTabs(history.period, "calorie", viewModel::setPeriod)
            }
            if (stats.daysLogged == 0) {
                item { EmptyHint(stringResource(R.string.calorie_period_empty)) }
            } else {
                item {
                    SummaryCard(stringResource(R.string.calorie_mean), stringResource(R.string.calories_short, stats.averageCalories.formatted()),
                        Icons.Outlined.LocalFireDepartment,
                        "${date.format(history.daily.first().date)} – ${date.format(history.daily.last().date)}")
                }
                item {
                    Row(Modifier.fillMaxWidth().cardSurface().padding(vertical = PageInset)) {
                        Metric(R.string.stat_days_logged, stringResource(R.string.stat_days_fraction, stats.daysLogged, stats.daysTotal))
                        Metric(R.string.stat_goal_days, stringResource(R.string.stat_percent, stats.validDaysPercent))
                        Metric(R.string.stat_streak, stringResource(R.string.stat_streak_days, stats.currentStreak))
                    }
                }
                item { key(history.period) { EnergyChart(history) } }
                item { GoalCalendar(history.daily, history.goal) }
            }
            history.macros?.let { macros ->
                item { key(history.period) { MacroHistoryCard(macros, history.goal) } }
            }
            item {
                Text(stringResource(R.string.calorie_log), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(CardGap))
                Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                    DateField("calorie", R.string.date_from, "from", filter.first, max = filter.second) { viewModel.setDateFilter(it, filter.second) }
                    DateField("calorie", R.string.date_to, "to", filter.second, min = filter.first) { viewModel.setDateFilter(filter.first, it) }
                }
            }
            if (history.days.isEmpty()) item { EmptyHint(stringResource(R.string.no_entries)) }
            items(history.days, key = { it.date.toEpochDay() }) { day ->
                Row(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                    Icon(if (day.goalMet) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                        stringResource(if (day.goalMet) R.string.goal_met else R.string.goal_missed),
                        tint = if (day.goalMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(date.format(day.date), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.calories_format, day.calories.formatted(), day.goal), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun EnergyChart(history: CalorieHistory) {
    val points = history.chart
    val year = history.period == StatsPeriod.YEAR
    val locale = LocalConfiguration.current.locales[0]
    val full = DateTimeFormatter.ofPattern(if (year) "LLLL yyyy" else "d MMMM", locale)
    var selected by rememberSaveable(points) { mutableIntStateOf(points.indexOfLast { it.calories > 0 }.coerceAtLeast(0)) }
    val point = points[selected]
    Column(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
        Text(stringResource(if (year) R.string.month_mean else R.string.energy_daily), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.goal_line, history.goal), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        HistoryBars(points.map { it.date }, points.map { it.calories }, history.period, selected,
            history.goal, points.map { stringResource(R.string.calories_short, it.calories.formatted()) }) { selected = it }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(full.format(point.date), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.calories_short, point.calories.formatted()), style = MaterialTheme.typography.titleMedium)
        }
        val target = history.macros?.target
        if (!year && target != null) MacroGoalProgress(listOf(point.protein, point.fat, point.carbs), target, history.goal)
        else MacroBreakdown(point.protein, point.fat, point.carbs)
    }
}

@Composable
private fun GoalCalendar(days: List<DailyStat>, goal: Int) {
    val colors = MaterialTheme.colorScheme
    val palette = colors.calorieScale
    Column(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
        Text(stringResource(R.string.goal_calendar), style = MaterialTheme.typography.titleMedium)
        HistoryCalendar(days.map { it.date }, days.map { CalorieStats.heatmapLevel(it.calories, goal) },
            days.map { stringResource(R.string.calories_short, it.calories.formatted()) }, palette)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("<60%", "60–<90%", "90–101%", ">101%").forEachIndexed { i, label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(palette[i], RoundedCornerShape(2.dp)))
                    Text(label, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(stringResource(R.string.goal_calendar_hint), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}
