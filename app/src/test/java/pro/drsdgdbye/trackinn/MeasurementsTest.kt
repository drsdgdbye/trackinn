package pro.drsdgdbye.trackinn

import com.google.gson.Gson
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Test
import pro.drsdgdbye.trackinn.data.export.*
import pro.drsdgdbye.trackinn.domain.settings.model.AppSettings
import pro.drsdgdbye.trackinn.domain.weight.model.*
import pro.drsdgdbye.trackinn.domain.weight.model.MeasurementType.*
import pro.drsdgdbye.trackinn.domain.weight.usecase.*

class MeasurementsTest {
    @Test fun independentDeltasAndRollingPeriods() {
        val today = LocalDate.of(2026, 12, 22)
        fun entry(type: MeasurementType, value: Double, days: Long) = WeightEntry(value = value, type = type,
            recordedAt = today.minusDays(days).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        val entries = listOf(entry(WEIGHT, 72.0, 0), entry(WAIST, 93.0, 1), entry(WEIGHT, 70.0, 6), entry(WAIST, 92.0, 7))
        val settings = AppSettings(weightTarget = 75f, waistEnabled = true, waistTarget = 85f)
        val calculate = CalculateMeasurementStatsUseCase()
        val data = calculate(entries, settings, MeasurementPeriod.WEEK, today, ZoneOffset.UTC)
        assertEquals(listOf(2.0, 1.0, null, null), data.rows.map { it.delta })
        assertEquals(listOf(1, -1, 0, 0), data.rows.map { it.progress })
        assertEquals(71.0, data.series.first().mean!!, 0.0)
        assertNull(data.series.last().change)
        assertEquals(1.0, calculate(entries, settings, MeasurementPeriod.MONTH, today, ZoneOffset.UTC).series.last().change!!, 0.0)
        val hidden = calculate(entries, settings.copy(waistEnabled = false), MeasurementPeriod.ALL, today, ZoneOffset.UTC)
        assertEquals(2, hidden.rows.size)
        assertEquals(WEIGHT, hidden.series.single().type)
    }

    @Test fun oldAndNewBackups() {
        val gson = Gson()
        val backup = ExportData(weightEntries = listOf(WeightBackup(5, 76.5, 100)), waistEntries = listOf(WaistBackup(7, 86.0, 150)))
        val json = gson.toJsonTree(backup).asJsonObject
        assertEquals(backup.waistEntries, parseBackup(json.toString(), gson).waistEntries)
        json.remove("waistEntries")
        val old = parseBackup(json.toString(), gson)
        assertTrue(old.waistEntries.isEmpty())
        assertEquals(backup.weightEntries, old.weightEntries)
        for (invalid in listOf(WaistBackup(5, 82.0, 10), WaistBackup(6, -1.0, 10))) {
            assertTrue(runCatching { parseBackup(gson.toJson(backup.copy(waistEntries = listOf(invalid))), gson) }.isFailure)
        }
    }
}
