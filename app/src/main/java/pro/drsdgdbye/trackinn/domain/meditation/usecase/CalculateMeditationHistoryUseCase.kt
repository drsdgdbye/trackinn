package pro.drsdgdbye.trackinn.domain.meditation.usecase

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import pro.drsdgdbye.trackinn.domain.meditation.model.*
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod

data class PracticePoint(val date: LocalDate, val minutes: Int, val sessions: Int)

data class MeditationHistory(
    val period: StatsPeriod,
    val stats: DashboardStats,
    val daily: List<PracticePoint>,
    val chart: List<PracticePoint>,
    val log: List<MeditationSession>
)

class CalculateMeditationHistoryUseCase {
    operator fun invoke(
        sessions: List<MeditationSession>, period: StatsPeriod, from: Long?, to: Long?,
        zone: ZoneId = ZoneId.systemDefault(), today: LocalDate = LocalDate.now(zone)
    ): MeditationHistory {
        fun date(time: Long) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
        val (start, end) = MeditationStats.getPeriodRange(today, period)
        val selected = MeditationStats.filterSessionsByRange(sessions, start, end, zone)
        val grouped = selected.groupBy { date(it.startedAt) }
        val daily = generateSequence(start) { it.plusDays(1) }.takeWhile { it <= end }.map { day ->
            val entries = grouped[day].orEmpty()
            PracticePoint(day, entries.sumOf { it.durationMinutes }, entries.size)
        }.toList()
        val chart = if (period != StatsPeriod.YEAR) daily else {
            daily.groupBy { it.date.withDayOfMonth(1) }.map { (month, days) ->
                PracticePoint(month, days.sumOf { it.minutes }, days.sumOf { it.sessions })
            }
        }
        val log = if (from == null && to == null) selected else MeditationStats.filterSessionsByRange(
            sessions, from?.let(::date) ?: LocalDate.MIN, to?.let(::date) ?: LocalDate.MAX, zone
        )
        val stats = MeditationStats.computeDashboardStats(selected, today, zone)
            .copy(currentStreak = MeditationStats.computeStreak(sessions, today, zone))
        return MeditationHistory(period, stats, daily, chart, log)
    }
}
