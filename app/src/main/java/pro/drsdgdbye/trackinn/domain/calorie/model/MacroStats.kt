package pro.drsdgdbye.trackinn.domain.calorie.model

import java.time.LocalDate
import kotlin.math.abs
import pro.drsdgdbye.trackinn.domain.settings.model.MacroGoal
import pro.drsdgdbye.trackinn.domain.settings.model.macroEnergyFactors

enum class MacroDayStatus { EMPTY, NO_MACROS, IN_PROGRESS, LOW_ENERGY, HIGH_ENERGY, MET, ABOVE_5, ABOVE_10, ABOVE_15, ABOVE_20 }

data class MacroDay(val day: DailyStat, val shares: List<Double>?, val deltas: List<Double>?, val status: MacroDayStatus) {
    val deviation get() = deltas?.maxOf { abs(it) }
}

data class MacroHistory(val target: MacroGoal, val days: List<MacroDay>, val shares: List<Double>?) {
    val achieved = days.count { it.status == MacroDayStatus.MET }
    val evaluated = days.count { it.status !in setOf(MacroDayStatus.EMPTY, MacroDayStatus.IN_PROGRESS) }
    val percent get() = if (evaluated == 0) null else achieved * 100 / evaluated
}

private fun shares(protein: Double, fat: Double, carbs: Double): List<Double>? {
    val energy = listOf(protein, fat, carbs).zip(macroEnergyFactors) { grams, factor -> grams * factor }
    val total = energy.sum()
    return if (total > 0) energy.map { it / total * 100 } else null
}

internal fun macroHistory(days: List<DailyStat>, logged: Set<LocalDate>, today: LocalDate, calories: Int,
                          target: MacroGoal): MacroHistory {
    val included = days.filter { it.date <= today && it.date in logged }
    return MacroHistory(target, days.map { day ->
        val actual = if (day.date <= today && day.date in logged) shares(day.protein, day.fat, day.carbs) else null
        val deltas = actual?.zip(target.percentages) { value, goal -> value - goal }
        val delta = deltas?.maxOf { abs(it) }
        // Запас только от погрешности Double на точных границах.
        val status = when {
            day.date > today || day.date !in logged -> MacroDayStatus.EMPTY
            delta != null && CalorieStats.isValidDay(day.calories, calories) && delta <= 5 + 1e-9 -> MacroDayStatus.MET
            day.date == today -> MacroDayStatus.IN_PROGRESS
            delta == null -> MacroDayStatus.NO_MACROS
            day.calories > calories -> MacroDayStatus.HIGH_ENERGY
            !CalorieStats.isValidDay(day.calories, calories) -> MacroDayStatus.LOW_ENERGY
            delta <= 10 + 1e-9 -> MacroDayStatus.ABOVE_5
            delta <= 15 + 1e-9 -> MacroDayStatus.ABOVE_10
            delta <= 20 + 1e-9 -> MacroDayStatus.ABOVE_15
            else -> MacroDayStatus.ABOVE_20
        }
        MacroDay(day, actual, deltas, status)
    }, shares(included.sumOf { it.protein }, included.sumOf { it.fat }, included.sumOf { it.carbs }))
}
