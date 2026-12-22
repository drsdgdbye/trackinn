package pro.drsdgdbye.trackinn.ui.weight

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.weight.model.*
import pro.drsdgdbye.trackinn.domain.weight.model.MeasurementType.*
import pro.drsdgdbye.trackinn.domain.weight.usecase.*
import pro.drsdgdbye.trackinn.ui.theme.*

internal val MeasurementType.label get() = if (this == WEIGHT) R.string.weight else R.string.waist
internal val MeasurementType.icon get() = if (this == WEIGHT) Icons.Outlined.MonitorWeight else Icons.Outlined.Straighten

@Composable
internal fun MeasurementType.display(value: Double?, signed: Boolean = false): String {
    if (value == null) return "—"
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { java.text.NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 2
        isGroupingUsed = false
    } }
    val number = format.format(if (kotlin.math.abs(value) < .005) 0.0 else value)
    val sign = if (signed && value >= .005) "+" else ""
    return stringResource(if (this == WEIGHT) R.string.weight_value_kg else R.string.waist_value, sign + number)
}

@Composable
internal fun MeasurementHeader(series: List<MeasurementSeries>, content: @Composable ColumnScope.(MeasurementSeries) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).paletteBackground(LocalPalette.current).padding(PageInset),
        horizontalArrangement = Arrangement.spacedBy(CardGap)) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            series.forEach { group ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                        Icon(group.type.icon, null, Modifier.size(20.dp))
                        Text(stringResource(group.type.label), style = MaterialTheme.typography.bodyMedium)
                    }
                    content(group)
                }
            }
        }
    }
}

@Composable
fun WeightScreen(onSettings: () -> Unit, onHistoryClick: () -> Unit, viewModel: WeightViewModel) {
    val state by viewModel.data.collectAsState()
    val data = state ?: return
    val both = data.series.size > 1
    val dialog by viewModel.dialog.collectAsState()
    var filter by rememberSaveable(both) { mutableStateOf<MeasurementType?>(null) }
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale).withZone(ZoneId.systemDefault()) }
    val rows = data.rows.filter { filter == null || it.entry.type == filter }
    fun add(type: MeasurementType) { viewModel.open(MeasurementDialogState(type)) }
    Scaffold(topBar = {
        SectionBar(stringResource(if (both) R.string.measurements else R.string.weight), onSettings) {
            IconButton(onHistoryClick, Modifier.testTag("weight.history")) {
                Icon(Icons.Default.BarChart, stringResource(R.string.weight_history))
            }
        }
    }, bottomBar = {
        if (!both) EditorBottomBar(stringResource(R.string.weight_add), "weight.add", add = true) { add(WEIGHT) }
        else Row(Modifier.fillMaxWidth().padding(horizontal = PageInset, vertical = CardGap), horizontalArrangement = Arrangement.spacedBy(CardGap)) {
            MeasurementType.entries.forEach { type ->
                Button({ add(type) }, Modifier.weight(1f).heightIn(min = 52.dp).testTag("${type.name.lowercase()}.add"),
                    shape = MaterialTheme.shapes.medium) {
                    Icon(Icons.Outlined.Add, null)
                    Text(stringResource(type.label))
                }
            }
        }
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(PageInset, CardGap),
            verticalArrangement = Arrangement.spacedBy(CardGap)) {
            item {
                MeasurementHeader(data.series) { group ->
                    val latest = data.rows.firstOrNull { it.entry.type == group.type }
                    Text(group.type.display(latest?.entry?.value), style = MaterialTheme.typography.headlineSmall)
                    if (group.target > 0) {
                        Text("${stringResource(R.string.weight_target_label)}: ${group.type.display(group.target)}", style = MaterialTheme.typography.bodySmall)
                        latest?.remaining?.let { gap ->
                            Text(if (gap < .005) stringResource(R.string.weight_target_reached)
                                else stringResource(R.string.weight_remaining, group.type.display(gap)), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Row(Modifier.padding(vertical = CardGap), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                    Icon(Icons.Outlined.CalendarToday, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(if (data.next == data.today) stringResource(if (both) R.string.measure_today else R.string.weight_remind_today)
                        else stringResource(if (both) R.string.measure_next else R.string.weight_remind_next,
                            data.next.dayOfWeek.getDisplayName(TextStyle.FULL, locale)), style = MaterialTheme.typography.bodyMedium)
                }
                if (both) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                    listOf(null, WEIGHT, WAIST).forEach { type ->
                        val count = data.rows.count { type == null || it.entry.type == type }
                        FilterChip(filter == type, { filter = type }, { Text("${stringResource(type?.label ?: R.string.filter_all)} · $count") })
                    }
                } else Text(stringResource(R.string.measure_log), style = MaterialTheme.typography.titleMedium)
            }
            if (rows.isEmpty()) item { EmptyHint(stringResource(if (both) R.string.measure_empty else R.string.weight_hint)) }
            items(rows, key = { it.entry.id }) { row ->
                val entry = row.entry
                val edit = { viewModel.open(MeasurementDialogState(entry.type, entry.id)) }
                val remove = { viewModel.open(MeasurementDialogState(entry.type, entry.id, delete = true)) }
                val editLabel = stringResource(R.string.measure_edit)
                val deleteLabel = stringResource(R.string.delete)
                SwipeActionRow(Icons.Outlined.Edit, edit, remove) {
                    Row(Modifier.fillMaxWidth().cardSurface().semantics {
                        customActions = listOf(CustomAccessibilityAction(editLabel) { edit(); true },
                            CustomAccessibilityAction(deleteLabel) { remove(); true })
                    }.padding(PageInset), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                        Icon(entry.type.icon, stringResource(entry.type.label), tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text(entry.type.display(entry.value), style = MaterialTheme.typography.titleMedium)
                            Text(date.format(Instant.ofEpochMilli(entry.recordedAt)), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (row.delta != null) Text(entry.type.display(row.delta, true), color = with(MaterialTheme.colorScheme) {
                            when { row.progress > 0 -> success; row.progress < 0 -> danger; else -> onSurfaceVariant }
                        })
                    }
                }
            }
        }
    }
    dialog?.let { action ->
        val row = data.rows.find { it.entry.id == action.id }
        val previous = if (action.id == null) data.rows.find { it.entry.type == action.type }?.entry?.value else row?.previous
        MeasurementDialog(action, row?.entry, previous, date, { viewModel.open(null) }, viewModel::confirm)
    }
}

@Composable
private fun MeasurementDialog(action: MeasurementDialogState, entry: WeightEntry?, previous: Double?, date: DateTimeFormatter,
                              close: () -> Unit, confirm: (Double?) -> Unit) {
    val type = action.type
    val initial = (entry?.value ?: previous)?.toBigDecimal()?.stripTrailingZeros()?.toPlainString().orEmpty()
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    val value = input.text.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
    val focus = remember { FocusRequester() }
    AlertDialog(onDismissRequest = close, title = {
        Text(stringResource(when {
            action.delete -> R.string.measure_delete
            entry != null -> R.string.measure_edit
            type == WEIGHT -> R.string.weight_add
            else -> R.string.waist_tracking
        }))
    }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(CardGap)) {
            if (action.delete && entry != null) {
                Text("${type.display(entry.value)} · ${date.format(Instant.ofEpochMilli(entry.recordedAt))}")
            } else if (!action.delete) {
                OutlinedTextField(input, { next ->
                    if (next.text.matches(Regex("[0-9]*([.,][0-9]*)?"))) input = next
                }, Modifier.fillMaxWidth().focusRequester(focus).testTag("${type.name.lowercase()}.input"),
                    label = { Text(stringResource(type.label)) }, singleLine = true, enabled = !action.saving,
                    suffix = { Text(stringResource(if (type == WEIGHT) R.string.measure_kg else R.string.measure_cm)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                LaunchedEffect(Unit) { focus.requestFocus() }
                if (previous != null) {
                    Text(stringResource(R.string.measure_previous, type.display(previous)))
                    if (value != null) Text(stringResource(R.string.measure_delta, type.display(WeightStats.computeDelta(value, previous), true)))
                }
            }
            if (action.failed) Text(stringResource(R.string.measure_error), color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        Button({ confirm(value) }, enabled = !action.saving && (if (action.delete) entry != null else value != null),
            colors = if (action.delete) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError) else ButtonDefaults.buttonColors()) {
            Text(stringResource(if (action.delete) R.string.delete else R.string.save))
        }
    }, dismissButton = { TextButton(close, enabled = !action.saving) { Text(stringResource(R.string.cancel)) } })
}
