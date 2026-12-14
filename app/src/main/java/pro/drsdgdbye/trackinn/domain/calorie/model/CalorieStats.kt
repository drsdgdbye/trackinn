package pro.drsdgdbye.trackinn.domain.calorie.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import pro.drsdgdbye.trackinn.domain.calorie.model.MealItemWithDate
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod

/**
 * Чистая логика статистики калорий, независимая от ViewModel и Android.
 * Все функции принимают now/zone/goal параметрами для детерминированного тестирования.
 */
internal object CalorieStats {

    /** Валидный день: есть записи и 60% <= ккал <= 100% цели. */
    fun isValidDay(calories: Double, goal: Int): Boolean {
        if (goal <= 0 || calories <= 0) return false
        return calories >= goal * 0.6 && calories <= goal
    }

    /**
     * Уровень теплокарты относительно цели:
     * 0 — белый (<60% цели или нет записей), 1 — жёлтый (60–80%),
     * 2 — зелёный (80–100%), 3 — красный (>100%).
     */
    fun heatmapLevel(calories: Double, goal: Int): Int = when {
        goal <= 0 || calories <= 0 -> 0
        else -> {
            val ratio = calories / goal
            when {
                ratio < 0.6 -> 0
                ratio <= 0.8 -> 1
                ratio <= 1.0 -> 2
                else -> 3
            }
        }
    }

    /** Ккал по дням (только дни с записями). */
    fun dailyCaloriesMap(
        items: List<MealItemWithDate>,
        zone: ZoneId
    ): Map<LocalDate, Double> {
        return items
            .groupBy { Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() }
            .mapValues { (_, dayItems) -> dayItems.sumOf { it.item.calories } }
    }

    /** БЖУ по дням (только дни с записями). */
    fun dailyMacroMap(
        items: List<MealItemWithDate>,
        zone: ZoneId
    ): Map<LocalDate, Triple<Double, Double, Double>> {
        return items
            .groupBy { Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() }
            .mapValues { (_, dayItems) ->
                Triple(
                    dayItems.sumOf { it.item.protein },
                    dayItems.sumOf { it.item.fat },
                    dayItems.sumOf { it.item.carbs }
                )
            }
    }

    fun filterByRange(
        items: List<MealItemWithDate>,
        start: LocalDate,
        end: LocalDate,
        zone: ZoneId
    ): List<MealItemWithDate> {
        return items.filter { item ->
            val itemDate = Instant.ofEpochMilli(item.date).atZone(zone).toLocalDate()
            !itemDate.isBefore(start) && !itemDate.isAfter(end)
        }
    }

    fun filterByEpochRange(
        items: List<MealItemWithDate>,
        filterStart: Long,
        filterEnd: Long,
        zone: ZoneId
    ): List<MealItemWithDate> {
        val start = Instant.ofEpochMilli(filterStart).atZone(zone).toLocalDate()
        val end = Instant.ofEpochMilli(filterEnd).atZone(zone).toLocalDate()
        return filterByRange(items, start, end, zone)
    }

    fun getPeriodRange(now: LocalDate, period: StatsPeriod): Pair<LocalDate, LocalDate> {
        return when (period) {
            StatsPeriod.WEEK -> {
                val weekStart = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                weekStart to weekStart.plusDays(6)
            }
            StatsPeriod.MONTH -> {
                now.withDayOfMonth(1) to now
            }
            StatsPeriod.YEAR -> {
                val daysCount = if (now.isLeapYear) 366 else 365
                now.minusDays((daysCount - 1).toLong()) to now
            }
        }
    }

    fun computeDashboardStats(
        items: List<MealItemWithDate>,
        now: LocalDate,
        period: StatsPeriod,
        zone: ZoneId,
        goal: Int
    ): DashboardStats {
        val daily = dailyCaloriesMap(items, zone)
        val streak = computeStreak(daily, now, goal)
        val (start, end) = getPeriodRange(now, period)
        val daysTotal = (ChronoUnit.DAYS.between(start, end) + 1).toInt()
        val logged = daily.filterKeys { it in start..end }.values
        val daysLogged = logged.size
        val averageCalories = if (logged.isEmpty()) 0.0 else logged.sum() / daysLogged
        var validDays = 0
        var current = start
        while (!current.isAfter(end)) {
            if (isValidDay(daily[current] ?: 0.0, goal)) validDays++
            current = current.plusDays(1)
        }
        val validPercent = if (daysTotal > 0) validDays * 100 / daysTotal else 0
        return DashboardStats(
            averageCalories = averageCalories,
            currentStreak = streak,
            daysLogged = daysLogged,
            daysTotal = daysTotal,
            validDaysPercent = validPercent
        )
    }

    /** Строгий стрик: подряд идущие валидные дни, заканчивающиеся сегодня. */
    fun computeStreak(
        daily: Map<LocalDate, Double>,
        today: LocalDate,
        goal: Int
    ): Int {
        var streak = 0
        var expected = today
        while (isValidDay(daily[expected] ?: 0.0, goal)) {
            streak++
            expected = expected.minusDays(1)
        }
        return streak
    }

    fun computeWeeklyStats(
        items: List<MealItemWithDate>,
        now: LocalDate,
        period: StatsPeriod,
        zone: ZoneId
    ): List<WeeklyStat> {
        val daily = dailyCaloriesMap(items, zone)
        val dailyMacros = dailyMacroMap(items, zone)
        return when (period) {
            StatsPeriod.WEEK -> emptyList()
            StatsPeriod.MONTH -> {
                val weeksCount = 4
                val result = mutableListOf<WeeklyStat>()
                for (i in (weeksCount - 1) downTo 0) {
                    val weekEnd = now.minusWeeks(i.toLong())
                    val weekStart = weekEnd.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    val weekEndClamped = weekEnd.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                    var calories = 0.0
                    var protein = 0.0
                    var fat = 0.0
                    var carbs = 0.0
                    var current = weekStart
                    while (!current.isAfter(weekEndClamped)) {
                        calories += daily[current] ?: 0.0
                        val macros = dailyMacros[current]
                        if (macros != null) {
                            protein += macros.first
                            fat += macros.second
                            carbs += macros.third
                        }
                        current = current.plusDays(1)
                    }
                    result.add(WeeklyStat(weekStart, calories, protein, fat, carbs))
                }
                result
            }
            StatsPeriod.YEAR -> {
                val result = mutableListOf<WeeklyStat>()
                for (i in 11 downTo 0) {
                    val monthStart = now.minusMonths(i.toLong()).withDayOfMonth(1)
                    val monthEnd = monthStart.plusMonths(1).minusDays(1)
                    var calories = 0.0
                    var protein = 0.0
                    var fat = 0.0
                    var carbs = 0.0
                    var current = monthStart
                    while (!current.isAfter(monthEnd)) {
                        calories += daily[current] ?: 0.0
                        val macros = dailyMacros[current]
                        if (macros != null) {
                            protein += macros.first
                            fat += macros.second
                            carbs += macros.third
                        }
                        current = current.plusDays(1)
                    }
                    result.add(WeeklyStat(monthStart, calories, protein, fat, carbs))
                }
                result
            }
        }
    }

    fun computeDailyStats(
        items: List<MealItemWithDate>,
        now: LocalDate,
        period: StatsPeriod,
        zone: ZoneId
    ): List<DailyStat> {
        val (start, end) = getPeriodRange(now, period)
        val daily = dailyCaloriesMap(items, zone)
        val dailyMacros = dailyMacroMap(items, zone)
        val result = mutableListOf<DailyStat>()
        var current = start
        while (!current.isAfter(end)) {
            val macros = dailyMacros[current] ?: Triple(0.0, 0.0, 0.0)
            result.add(DailyStat(current, daily[current] ?: 0.0, macros.first, macros.second, macros.third))
            current = current.plusDays(1)
        }
        return result
    }
}

data class DashboardStats(
    val averageCalories: Double = 0.0,
    val currentStreak: Int = 0,
    val daysLogged: Int = 0,
    val daysTotal: Int = 0,
    val validDaysPercent: Int = 0
)

data class WeeklyStat(
    val weekStart: LocalDate,
    val totalCalories: Double,
    val totalProtein: Double = 0.0,
    val totalFat: Double = 0.0,
    val totalCarbs: Double = 0.0
)

data class DailyStat(
    val date: LocalDate,
    val calories: Double,
    val protein: Double = 0.0,
    val fat: Double = 0.0,
    val carbs: Double = 0.0
)

data class DaySummary(
    val date: LocalDate,
    val calories: Double,
    val goal: Int,
    val goalMet: Boolean
)
