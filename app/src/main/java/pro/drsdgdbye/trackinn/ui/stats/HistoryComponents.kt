package pro.drsdgdbye.trackinn.ui.stats

import android.app.DatePickerDialog
import android.content.Context
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod
import pro.drsdgdbye.trackinn.ui.theme.*

@Composable
internal fun PeriodTabs(current: StatsPeriod, section: String, onSelect: (StatsPeriod) -> Unit) {
    Row(Modifier.fillMaxWidth().cardSurface().selectableGroup().padding(4.dp)) {
        StatsPeriod.entries.forEach { period ->
            val selected = current == period
            val label = when (period) {
                StatsPeriod.WEEK -> R.string.tab_week
                StatsPeriod.MONTH -> R.string.tab_month
                StatsPeriod.YEAR -> R.string.tab_year
            }
            Box(Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                .testTag("$section.history.tab.${period.name.lowercase()}")
                .selectable(selected, role = Role.Tab) { onSelect(period) }
                .heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(label), style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
internal fun RowScope.Metric(label: Int, value: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(label), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun RowScope.DateField(section: String, label: Int, key: String, value: Long?, min: Long? = null, max: Long? = null, change: (Long?) -> Unit) {
    val context = (LocalActivityResultRegistryOwner.current as? Context) ?: LocalContext.current
    val tag = "$section.history.date.$key"
    val date = value?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
    Row(Modifier.weight(1f).cardSurface(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).testTag(if (value == null) "$tag.pick" else tag).clickable {
            val initial = date ?: LocalDate.now()
            DatePickerDialog(context, { _, y, m, d ->
                change(LocalDate.of(y, m + 1, d).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
            }, initial.year, initial.monthValue - 1, initial.dayOfMonth).apply {
                min?.let { datePicker.minDate = it }
                max?.let { datePicker.maxDate = it }
            }.show()
        }.heightIn(min = 48.dp).padding(horizontal = CardGap), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(CardGap))
            if (date == null) Icon(Icons.Outlined.CalendarToday, stringResource(R.string.task_select_date), Modifier.size(18.dp))
            else Text(date.format(DateTimeFormatter.ofPattern("dd.MM.yy")), style = MaterialTheme.typography.bodySmall)
        }
        if (value != null) IconButton({ change(null) }, Modifier.testTag("$tag.clear")) {
            Icon(Icons.Outlined.Close, stringResource(R.string.clear))
        }
    }
}

@Composable
internal fun HistoryBars(dates: List<LocalDate>, points: List<Double>, period: StatsPeriod, selected: Int,
                         goal: Int?, descriptions: List<String>, onSelect: (Int) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val short = DateTimeFormatter.ofPattern(when (period) {
        StatsPeriod.WEEK -> "EE"
        StatsPeriod.MONTH -> "d"
        StatsPeriod.YEAR -> "MMM"
    }, locale)
    val full = DateTimeFormatter.ofPattern(if (period == StatsPeriod.YEAR) "LLLL yyyy" else "d MMMM", locale)
    val scale = maxOf(1.0, goal?.toDouble() ?: 0.0, points.max()).toFloat()
    val scroll = rememberScrollState()
    LaunchedEffect(points) { scroll.scrollTo((scroll.maxValue * selected.toFloat() / points.lastIndex.coerceAtLeast(1)).toInt()) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = if (points.size <= 7) maxWidth / points.size else maxOf(48.dp, maxWidth / 7)
        val height = 112.dp
        Box(Modifier.horizontalScroll(scroll)) {
            Row(Modifier.selectableGroup()) {
                points.forEachIndexed { index, day ->
                    val chosen = selected == index
                    val description = full.format(dates[index]) + ": " + descriptions[index]
                    Column(Modifier.width(width).semantics { contentDescription = description }
                        .selectable(chosen) { onSelect(index) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(height).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                            Box(Modifier.width(22.dp).height(maxOf(2.dp, height * (day.toFloat() / scale)))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = if (chosen) 1f else .38f), RoundedCornerShape(6.dp)))
                        }
                        Text(short.format(dates[index]), Modifier.padding(top = CardGap), style = MaterialTheme.typography.labelMedium,
                            color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (goal != null) HorizontalDivider(Modifier.width(width * points.size).offset(y = height * (1f - goal.coerceAtLeast(0).toFloat() / scale)),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun HistoryCalendar(days: List<LocalDate>, levels: List<Int>, descriptions: List<String>, palette: List<Color>,
                             selected: Int? = null, onSelect: ((Int) -> Unit)? = null) {
    val scroll = rememberScrollState()
    LaunchedEffect(days) { scroll.scrollTo(scroll.maxValue) }
    val weeks = (List<Int?>(days.first().dayOfWeek.value - 1) { null } + days.indices).chunked(7)
    val year = weeks.size > 6
    val rows = if (year) List(7) { i -> weeks.map { it.getOrNull(i) } } else weeks
    val locale = LocalConfiguration.current.locales[0]
    if (!year) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            java.time.DayOfWeek.entries.forEach { day ->
                Text(day.getDisplayName(java.time.format.TextStyle.SHORT, locale), Modifier.weight(1f),
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val size = if (year) (if (onSelect == null) 13.dp else 24.dp) else (maxWidth - 24.dp) / 7
        Column(Modifier.horizontalScroll(scroll), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { day ->
                        val level = day?.let { levels[it] } ?: 0
                        val description = day?.let { "${days[it]}: ${descriptions[it]}" }.orEmpty()
                         val action = if (day != null && onSelect != null) Modifier
                             .clickable { onSelect(day) }.semantics { this.selected = day == selected }
                         else Modifier
                         val outline = if (day != null && day == selected) Modifier.border(2.dp,
                             MaterialTheme.colorScheme.onSurface, RoundedCornerShape(5.dp)) else Modifier
                         Box(Modifier.width(size).height(if (year) size else 32.dp).semantics { contentDescription = description }
                             .then(action)
                             .then(outline)
                             .background(if (day == null) Color.Transparent else palette[level], RoundedCornerShape(5.dp)),
                             contentAlignment = Alignment.Center) {
                             if (day != null && (!year || day == selected)) Text(days[day].dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium,
                                 color = if (palette[level].luminance() > .18f) Color.Black else Color.White)
                        }
                    }
                }
            }
        }
    }
}
