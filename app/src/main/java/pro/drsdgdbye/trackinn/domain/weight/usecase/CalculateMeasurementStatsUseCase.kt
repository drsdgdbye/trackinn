package pro.drsdgdbye.trackinn.domain.weight.usecase

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import pro.drsdgdbye.trackinn.domain.settings.model.AppSettings
import pro.drsdgdbye.trackinn.domain.weight.model.*

enum class MeasurementPeriod { WEEK, MONTH, YEAR, ALL }

data class MeasurementRow(val entry: WeightEntry, val previous: Double?, val target: Double) {
    val delta = WeightStats.computeDelta(entry.value, previous)
    val remaining = WeightStats.computeRemaining(entry.value, target)?.let(::abs)
    val progress = if (remaining == null || previous == null) 0 else
        abs(previous - target).compareTo(remaining)
}

data class MeasurementSeries(val type: MeasurementType, val target: Double, val entries: List<WeightEntry>) {
    val change = if (entries.size < 2) null else entries.last().value - entries.first().value
    val min = entries.minOfOrNull { it.value }
    val max = entries.maxOfOrNull { it.value }
    val mean = if (entries.isEmpty()) null else entries.sumOf { it.value } / entries.size
}

data class Measurements(val rows: List<MeasurementRow>, val series: List<MeasurementSeries>,
                        val next: LocalDate, val today: LocalDate)

class CalculateMeasurementStatsUseCase {
    operator fun invoke(entries: List<WeightEntry>, settings: AppSettings, period: MeasurementPeriod,
                        today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): Measurements {
        val targets = buildMap {
            put(MeasurementType.WEIGHT, settings.weightTarget.toString().toDouble())
            if (settings.waistEnabled) put(MeasurementType.WAIST, settings.waistTarget.toString().toDouble())
        }
        val start = when (period) {
            MeasurementPeriod.WEEK -> today.minusDays(6)
            MeasurementPeriod.MONTH -> today.minusDays(29)
            MeasurementPeriod.YEAR -> today.minusYears(1).plusDays(1)
            MeasurementPeriod.ALL -> null
        }?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MIN_VALUE
        val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val previous = mutableMapOf<MeasurementType, Double>()
        val rows = entries.asReversed().mapNotNull { entry ->
            val target = targets[entry.type] ?: return@mapNotNull null
            MeasurementRow(entry, previous.put(entry.type, entry.value), target)
        }
        val series = targets.map { (type, target) ->
            MeasurementSeries(type, target, rows.map { it.entry }.filter { it.type == type && it.recordedAt in start until end })
        }
        return Measurements(rows.asReversed(), series, WeightStats.nextWeighInDate(settings.weightWeighInDay, today), today)
    }
}
