package pro.drsdgdbye.trackinn.ui.meditation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.meditation.usecase.PracticePoint
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod
import pro.drsdgdbye.trackinn.ui.stats.*
import pro.drsdgdbye.trackinn.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeditationHistoryScreen(onBack: () -> Unit, viewModel: MeditationViewModel) {
    val state by viewModel.history.collectAsState()
    val filter by viewModel.dateFilter.collectAsState()
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }
    val timestamp = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", locale).withZone(ZoneId.systemDefault()) }
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.meditation_history)) }, navigationIcon = {
            IconButton(onBack, Modifier.testTag("meditation.history.back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
            }
        })
    }) { padding ->
        val history = state ?: return@Scaffold
        val stats = history.stats
        LazyColumn(Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = PageInset, vertical = CardGap),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { PeriodTabs(history.period, "meditation", viewModel::setPeriod) }
            if (stats.totalSessions == 0) {
                item { EmptyHint(stringResource(R.string.practice_empty)) }
            } else {
                item {
                    SummaryCard(stringResource(R.string.practice_time), duration(stats.totalMinutes), Icons.Outlined.SelfImprovement,
                        if (history.daily.size == 1) date.format(history.daily.first().date)
                        else "${date.format(history.daily.first().date)} – ${date.format(history.daily.last().date)}")
                }
                item {
                    Row(Modifier.fillMaxWidth().cardSurface().padding(vertical = PageInset)) {
                        Metric(R.string.stat_total_sessions, stats.totalSessions.toString())
                        Metric(R.string.practice_finished, stringResource(R.string.stat_percent, stats.completionRate))
                        Metric(R.string.practice_streak, stringResource(R.string.stat_streak_days, stats.currentStreak))
                    }
                }
                item { key(history.period) { PracticeChart(history.chart, history.period) } }
                item { PracticeCalendar(history.daily) }
            }
            item {
                Text(stringResource(R.string.practice_log), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(if (filter == (null to null)) R.string.practice_period else R.string.practice_custom),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(CardGap))
                Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                    DateField("meditation", R.string.date_from, "from", filter.first, max = filter.second) { viewModel.setDateFilter(it, filter.second) }
                    DateField("meditation", R.string.date_to, "to", filter.second, min = filter.first) { viewModel.setDateFilter(filter.first, it) }
                }
            }
            if (history.log.isEmpty()) item { EmptyHint(stringResource(R.string.no_sessions)) }
            items(history.log, key = { it.id }) { session ->
                Row(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(if (session.wasCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.StopCircle, null,
                        tint = if (session.wasCompleted) MaterialTheme.colorScheme.success else MaterialTheme.colorScheme.warning)
                    Column(Modifier.weight(1f)) {
                        Text(timestamp.format(Instant.ofEpochMilli(session.startedAt)), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(if (session.wasCompleted) R.string.practice_done else R.string.practice_stopped),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(duration(session.durationMinutes), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun duration(minutes: Int) = if (minutes < 60) stringResource(R.string.stat_minutes, minutes)
    else stringResource(R.string.stat_hours, minutes / 60, minutes % 60)

@Composable
private fun PracticeChart(points: List<PracticePoint>, period: StatsPeriod) {
    val year = period == StatsPeriod.YEAR
    val locale = LocalConfiguration.current.locales[0]
    val label = DateTimeFormatter.ofPattern(if (year) "LLLL yyyy" else "d MMMM", locale)
    var selected by rememberSaveable(points) { mutableIntStateOf(points.indexOfLast { it.sessions > 0 }.coerceAtLeast(0)) }
    val point = points[selected.coerceIn(points.indices)]
    Column(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
        Text(stringResource(if (year) R.string.practice_months else R.string.practice_days), style = MaterialTheme.typography.titleMedium)
        HistoryBars(points.map { it.date }, points.map { it.minutes.toDouble() }, period, selected, null,
            points.map { duration(it.minutes) }) { selected = it }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label.format(point.date), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.practice_sessions, point.sessions), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(duration(point.minutes), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun PracticeCalendar(days: List<PracticePoint>) {
    val palette = MaterialTheme.colorScheme.practiceScale
    Column(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
        Text(stringResource(R.string.practice_calendar), style = MaterialTheme.typography.titleMedium)
        HistoryCalendar(days.map { it.date }, days.map { ((it.minutes + 9) / 10).coerceIn(0, 4) },
            days.map { duration(it.minutes) }, palette)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("0", "1–10", "11–20", "21–30", "31+").forEachIndexed { index, label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(palette[index], CircleShape))
                    Text(label, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
