package pro.drsdgdbye.trackinn.ui.weight

import pro.drsdgdbye.trackinn.ui.theme.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import pro.drsdgdbye.trackinn.domain.weight.usecase.MeasurementPeriod
import pro.drsdgdbye.trackinn.domain.weight.model.MeasurementType
import pro.drsdgdbye.trackinn.ui.stats.Metric
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.decoration.Decoration
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.DashedShape
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import java.time.format.DateTimeFormatter
import java.time.Instant
import java.time.ZoneId
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.weight.model.WeightEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightHistoryScreen(
    onBack: () -> Unit,
    viewModel: WeightViewModel
) {
    val state by viewModel.data.collectAsState()
    val data = state ?: return
    val period by viewModel.period.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.weight_history)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("weight.history.back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = PageInset),
            verticalArrangement = Arrangement.spacedBy(CardGap), contentPadding = PaddingValues(vertical = CardGap)
        ) {
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                    MeasurementPeriod.entries.forEach { range ->
                        FilterChip(period == range, { viewModel.period.value = range }, label = {
                            Text(stringResource(when (range) {
                                MeasurementPeriod.WEEK -> R.string.tab_week
                                MeasurementPeriod.MONTH -> R.string.tab_month
                                MeasurementPeriod.YEAR -> R.string.tab_year
                                MeasurementPeriod.ALL -> R.string.filter_all
                            }))
                        })
                    }
                }
                Text(stringResource(R.string.measure_change), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(CardGap))
                MeasurementHeader(data.series) { group ->
                    Text(group.type.display(group.change, true), style = MaterialTheme.typography.headlineSmall)
                }
            }
            items(data.series, key = { it.type.name }) { group ->
                val type = group.type
                val entries = group.entries
                Column(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
                    Text(stringResource(if (type == MeasurementType.WEIGHT) R.string.measure_weight_chart else R.string.measure_waist_chart),
                        style = MaterialTheme.typography.titleMedium)
                    if (entries.isNotEmpty()) {
                        Text(if (entries.size == 1) type.display(entries.first().value)
                            else "${type.display(entries.first().value)} → ${type.display(entries.last().value)}")
                    }
                    if (entries.size < 2) Text(stringResource(if (entries.isEmpty()) R.string.weight_no_entries else R.string.weight_chart_min_entries))
                    else {
                        WeightLineChart(entries, group.target)
                        Row(Modifier.fillMaxWidth()) {
                            Metric(R.string.measure_min, type.display(group.min))
                            Metric(R.string.measure_max, type.display(group.max))
                            Metric(R.string.measure_mean, type.display(group.mean))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightLineChart(
    entries: List<WeightEntry>,
    targetWeight: Double
) {
    val zone = ZoneId.systemDefault()
    val configuration = LocalConfiguration.current
    val chartLocale = configuration.locales[0]
    val first = entries.first().recordedAt
    val span = (entries.last().recordedAt - first).coerceAtLeast(1L)
    val labels = remember(span, zone, chartLocale) {
        DateTimeFormatter.ofPattern(when {
            span < 600_000 -> "HH:mm:ss"
            span < 86_400_000 -> "HH:mm"
            span < 31_536_000_000 -> "d MMM"
            else -> "MMM yy"
        }, chartLocale).withZone(zone)
    }

    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(entries) {
        modelProducer.runTransaction {
            lineModel {
                series(x = entries.map { (it.recordedAt - first).toDouble() / span * 100 }, y = entries.map { it.value })
            }
        }
    }

    val valueFormatter = remember(labels, first, span) {
        CartesianValueFormatter { _, value, _ ->
            labels.format(Instant.ofEpochMilli(first + (value / 100 * span).toLong()))
        }
    }

    val seriesColor = MaterialTheme.colorScheme.primary
    val point = rememberShapeComponent(
        fill = Fill(seriesColor),
        shape = CircleShape
    )
    val lineLayer = rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.rememberLine(
                fill = LineCartesianLayer.LineFill.single(Fill(seriesColor)),
                stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.dp),
                pointProvider = LineCartesianLayer.PointProvider.single(
                    LineCartesianLayer.Point(component = point, size = 8.dp)
                )
            )
        ),
        rangeProvider = remember(targetWeight) { WeightRangeProvider(targetWeight) }
    )

    val axisLabelColor = MaterialTheme.colorScheme.onSurface
    val axisLabelStyle = androidx.compose.ui.text.TextStyle(color = axisLabelColor)

    val decorations: List<Decoration> = if (targetWeight > 0) {
        val targetLabel = stringResource(R.string.weight_target_label) + ": " + entries.first().type.display(targetWeight)
        listOf(
            HorizontalLine(
                y = { targetWeight },
                line = rememberLineComponent(
                    fill = Fill(MaterialTheme.colorScheme.success),
                    shape = DashedShape(CircleShape, 6.dp, 4.dp),
                    thickness = 2.dp
                ),
                labelComponent = rememberTextComponent(
                    style = axisLabelStyle,
                ),
                label = { targetLabel }
            )
        )
    } else {
        emptyList()
    }

    CartesianChartHost(
        chart = rememberCartesianChart(
            lineLayer,
            getXStep = { 10.0 },
            startAxis = VerticalAxis.rememberStart(
                label = rememberTextComponent(
                    style = axisLabelStyle,
                ),
            ),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = valueFormatter,
                label = rememberTextComponent(
                    style = axisLabelStyle,
                ),
            ),
            decorations = decorations
        ),
        modelProducer = modelProducer,
        scrollState = rememberVicoScrollState(scrollEnabled = false),
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
    )
}

private class WeightRangeProvider(
    private val targetWeight: Double
) : CartesianLayerRangeProvider {
    override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore): Double {
        val span = (maxY - minY).coerceAtLeast(1.0)
        val padding = span * 0.1
        val dataMin = minY - padding
        return if (targetWeight > 0) minOf(dataMin, targetWeight - padding) else dataMin
    }

    override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore): Double {
        val span = (maxY - minY).coerceAtLeast(1.0)
        val padding = span * 0.1
        val dataMax = maxY + padding
        return if (targetWeight > 0) maxOf(dataMax, targetWeight + padding) else dataMax
    }
}
