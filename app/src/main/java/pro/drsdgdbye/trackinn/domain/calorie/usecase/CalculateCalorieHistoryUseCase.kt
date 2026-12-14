package pro.drsdgdbye.trackinn.domain.calorie.usecase

import java.time.LocalDate
import java.time.ZoneId
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod

data class CalorieHistory(
    val dashboard: DashboardStats,
    val weekly: List<WeeklyStat>,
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
        val filteredItems = if (filterStart != null && filterEnd != null) {
            CalorieStats.filterByEpochRange(items, filterStart, filterEnd, zone)
        } else {
            items
        }
        val dashboard = CalorieStats.computeDashboardStats(items, now, period, zone, goal)
        val weekly = CalorieStats.computeWeeklyStats(items, now, period, zone)
        val daily = CalorieStats.computeDailyStats(items, now, period, zone)
        val days = CalorieStats.dailyCaloriesMap(filteredItems, zone)
            .map { (date, calories) ->
                DaySummary(
                    date = date,
                    calories = calories,
                    goal = goal,
                    goalMet = CalorieStats.isValidDay(calories, goal)
                )
            }
            .sortedByDescending { it.date }
        return CalorieHistory(dashboard, weekly, daily, days)
    }
}
