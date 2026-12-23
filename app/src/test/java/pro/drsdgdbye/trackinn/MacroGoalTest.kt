package pro.drsdgdbye.trackinn

import com.google.gson.GsonBuilder
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test
import pro.drsdgdbye.trackinn.data.export.macroGoal
import pro.drsdgdbye.trackinn.data.export.ExportData
import pro.drsdgdbye.trackinn.data.export.parseBackup
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.model.MacroDayStatus.*
import pro.drsdgdbye.trackinn.domain.settings.model.MacroGoal

class MacroGoalTest {
    private val today = LocalDate.of(2026, 12, 21)
    private val goal = MacroGoal(enabled = true)

    @Test fun plannedGramsFollowCalorieGoalAndEnergyFactors() {
        assertEquals(listOf(150.0, 600.0 / 9, 200.0), goal.grams(2000))
        assertEquals(listOf(112.5, 50.0, 150.0), goal.grams(1500))
        assertEquals(listOf(0.0, 0.0, 500.0), MacroGoal(true, 0, 0, 100).grams(2000))
        for (carbs in listOf(-1, 39, 41, 101)) assertTrue(runCatching { MacroGoal(carbs = carbs) }.isFailure)
    }

    @Test fun exactBoundariesAndEnergyGate() {
        fun status(calories: Double, delta: Double): MacroDayStatus {
            val date = today.minusDays(1)
            val day = DailyStat(date, calories, (30 + delta) / 4, (30 - delta) / 9, 10.0)
            return macroHistory(listOf(day), setOf(date), today, 2000, goal).days.single().status
        }
        for ((delta, expected) in listOf(0.0 to MET, 5.0 to MET, 5.001 to ABOVE_5, 10.0 to ABOVE_5,
            10.001 to ABOVE_10, 15.0 to ABOVE_10, 15.001 to ABOVE_15, 20.0 to ABOVE_15, 20.001 to ABOVE_15)) {
            assertEquals(expected, status(2000.0, delta))
        }
        assertEquals(LOW_ENERGY, status(1799.99, 0.0))
        assertEquals(MET, status(1800.0, 0.0))
        assertEquals(MET, status(2020.0, 0.0))
        assertEquals(ABOVE_5, status(2020.0, 6.0))
        assertEquals(HIGH_ENERGY, status(2020.01, 0.0))
    }

    @Test fun periodExcludesEmptyAndUnfinishedDaysFromRateButUsesRecordedEnergy() {
        val past = today.minusDays(1)
        val missing = today.minusDays(2)
        val tomorrow = today.plusDays(1)
        val days = listOf(DailyStat(missing, 1300.0), DailyStat(past, 2000.0, 150.0, 600.0 / 9, 200.0),
            DailyStat(today, 200.0, 50.0), DailyStat(tomorrow, 200.0, 50.0), DailyStat(today.minusDays(3), 0.0))
        val logged = setOf(missing, past, today, tomorrow)
        val stats = macroHistory(days, logged, today, 2000, goal)
        assertEquals(listOf(NO_MACROS, MET, IN_PROGRESS, EMPTY, EMPTY), stats.days.map { it.status })
        assertEquals(50, stats.percent)
        assertEquals(800.0 / 2200 * 100, stats.shares!!.first(), 1e-9)
        val successfulToday = days[1].copy(date = today)
        assertEquals(100, macroHistory(listOf(successfulToday), logged, today, 2000, goal).percent)
    }

    @Test fun backupSettingsAcceptOldCopiesAndRejectInvalidInput() {
        val gson = GsonBuilder().serializeNulls().create()
        fun read(fields: Map<String, Any?>) = parseBackup(gson.toJson(ExportData(settings = fields)), gson).settings.macroGoal()
        assertEquals(MacroGoal(), read(emptyMap()))
        val fields = mapOf("macro_goal_enabled" to true, "macro_protein_percent" to 35,
            "macro_fat_percent" to 25, "macro_carbs_percent" to 40)
        assertEquals(MacroGoal(true, 35, 25, 40), read(fields))
        for (bad in listOf(null, -1, 30, 35.5, "35")) {
            assertTrue(runCatching { read(fields + ("macro_protein_percent" to bad)) }.isFailure)
        }
    }
}
