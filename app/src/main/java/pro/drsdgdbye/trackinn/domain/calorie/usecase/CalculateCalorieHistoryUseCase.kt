package pro.drsdgdbye.trackinn.domain.calorie.usecase

import java.time.LocalDate
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod

data class CalorieHistory(
    val dashboard: DashboardStats,
    val period: StatsPeriod,
    val goal: Int,
    val chart: List<DailyStat>,
    val daily: List<DailyStat>,
    val days: List<DaySummary>
)

class CalculateCalorieHistoryUseCase {
    operator fun invoke(
        items: List<MealItemWithDate>,
        goal: Int,
        period: StatsPeriod,
        filterStart: Long?,
        filterEnd: Long?
    ): CalorieHistory {
        val now = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val start = filterStart?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        val end = filterEnd?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        val dashboard = CalorieStats.computeDashboardStats(items, now, period, zone, goal)
        val daily = CalorieStats.computeDailyStats(items, now, period, zone)
        val logged = CalorieStats.dailyCaloriesMap(items, zone)
        val chart = if (period != StatsPeriod.YEAR) daily else {
            daily.groupBy { YearMonth.from(it.date) }.map { (month, group) ->
                val count = group.count { it.date in logged }.coerceAtLeast(1)
                DailyStat(month.atDay(1), group.sumOf { it.calories } / count,
                    group.sumOf { it.protein } / count, group.sumOf { it.fat } / count, group.sumOf { it.carbs } / count)
            }
        }
        val days = logged.filterKeys { (start == null || it >= start) && (end == null || it <= end) }
            .map { (date, calories) ->
                DaySummary(
                    date = date,
                    calories = calories,
                    goal = goal,
                    goalMet = CalorieStats.isValidDay(calories, goal)
                )
            }
            .sortedByDescending { it.date }
        return CalorieHistory(dashboard, period, goal, chart, daily, days)
    }
}
