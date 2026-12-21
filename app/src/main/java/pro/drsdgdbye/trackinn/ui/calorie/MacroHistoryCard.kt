package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.MacroDayStatus
import pro.drsdgdbye.trackinn.domain.calorie.model.MacroDayStatus.*
import pro.drsdgdbye.trackinn.domain.calorie.model.MacroHistory
import pro.drsdgdbye.trackinn.ui.stats.HistoryCalendar
import pro.drsdgdbye.trackinn.ui.theme.*

@Composable
internal fun MacroHistoryCard(history: MacroHistory, calories: Int) {
    val days = history.days
    val dates = days.map { it.day.date }
    var selectedDate by rememberSaveable { mutableStateOf<Long?>(null) }
    val index = days.indexOfFirst { it.day.date.toEpochDay() == selectedDate }.takeIf { it >= 0 }
        ?: days.indexOfLast { it.status != EMPTY }.coerceAtLeast(0)
    val point = days[index]
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val surface = colors.surfaceContainer
    val palette = MacroDayStatus.entries.map { status ->
        when (status) {
            EMPTY -> surface
            NO_MACROS -> colors.outlineVariant
            IN_PROGRESS -> colors.secondaryContainer
            LOW_ENERGY, HIGH_ENERGY -> colors.outline
            MET -> accent
            ABOVE_5 -> lerp(surface, accent, .8f)
            ABOVE_10 -> lerp(surface, accent, .64f)
            ABOVE_15 -> lerp(surface, accent, .48f)
            ABOVE_20 -> lerp(surface, accent, .32f)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }
    val target = history.target.percentages.map(Int::toDouble)
    Column(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.macro_balance), style = MaterialTheme.typography.titleMedium)
            history.percent?.let { Text(stringResource(R.string.stat_percent, it), style = MaterialTheme.typography.titleMedium) }
        }
        Text(stringResource(R.string.macro_current_settings), style = MaterialTheme.typography.bodySmall)
        MacroShareTable(target, history.shares, showBars = true)
        HorizontalDivider()
        HistoryCalendar(dates, days.map { it.status.ordinal }, days.map {
            val status = stringResource(it.status.label)
            it.deviation?.let { delta -> "$status · ${stringResource(R.string.macro_max_delta, delta.formatted())}" } ?: status
        }, palette, index) { selectedDate = dates[it].toEpochDay() }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(CardGap)) {
            listOf(MET to "0–5", ABOVE_5 to ">5–10", ABOVE_10 to ">10–15", ABOVE_15 to ">15–20", ABOVE_20 to ">20").forEach { (status, range) ->
                Legend(palette[status.ordinal], stringResource(R.string.macro_points, range))
            }
            Legend(palette[LOW_ENERGY.ordinal], stringResource(R.string.macro_outside_energy))
            Legend(palette[IN_PROGRESS.ordinal], stringResource(R.string.macro_in_progress))
            Legend(palette[NO_MACROS.ordinal], stringResource(R.string.macro_no_macros))
        }
        Text(stringResource(R.string.macro_achieved_days, history.achieved, history.evaluated), style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        Text(format.format(point.day.date), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(point.status.label))
        if (point.status != EMPTY) {
            Text(stringResource(R.string.calories_format, point.day.calories.formatted(), calories))
            MacroShareTable(target, point.shares, point.deltas)
            point.deviation?.let { Text(stringResource(R.string.macro_max_delta, it.formatted())) }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(9.dp).background(color, RoundedCornerShape(2.dp)))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun MacroShareTable(target: List<Double>, actual: List<Double>?,
                            deltas: List<Double>? = actual?.zip(target) { a, t -> a - t }, showBars: Boolean = false) {
    val rows = listOf(
        stringResource(R.string.macro_target) to target.map { stringResource(R.string.macro_percent, it.formatted()) },
        stringResource(R.string.macro_actual) to (actual?.map { stringResource(R.string.macro_percent, it.formatted()) } ?: List(3) { "—" }),
        stringResource(R.string.macro_delta) to (deltas?.map { stringResource(R.string.macro_points, it.signed()) } ?: List(3) { "—" })
    )
    ShareRow("", macroLabels.map { stringResource(it) })
    rows.forEachIndexed { index, (label, values) ->
        ShareRow(label, values)
        if (showBars && index == 0) MacroSegments(target)
        if (showBars && index == 1 && actual != null) MacroSegments(actual)
    }
}

@Composable
private fun ShareRow(label: String, values: List<String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, Modifier.weight(.9f), style = MaterialTheme.typography.bodySmall)
        values.forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall) }
    }
}

private val MacroDayStatus.label get() = when (this) {
    EMPTY -> R.string.macro_no_entries
    NO_MACROS -> R.string.macro_no_macros
    IN_PROGRESS -> R.string.macro_in_progress
    LOW_ENERGY -> R.string.macro_low_energy
    HIGH_ENERGY -> R.string.macro_high_energy
    MET -> R.string.goal_met
    else -> R.string.goal_missed
}
