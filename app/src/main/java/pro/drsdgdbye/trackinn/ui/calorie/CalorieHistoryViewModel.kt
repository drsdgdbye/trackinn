package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.DailyStat
import pro.drsdgdbye.trackinn.domain.calorie.model.DashboardStats
import pro.drsdgdbye.trackinn.domain.calorie.model.DaySummary
import pro.drsdgdbye.trackinn.domain.calorie.model.WeeklyStat
import pro.drsdgdbye.trackinn.domain.calorie.usecase.CalculateCalorieHistoryUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveMealHistoryUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.ObserveSettingsUseCase
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod

class CalorieHistoryViewModel(
    calculateHistory: CalculateCalorieHistoryUseCase,
    observeMealHistory: ObserveMealHistoryUseCase,
    observeSettings: ObserveSettingsUseCase
) : ViewModel() {
    private val settings = observeSettings()

    private val _selectedPeriod = MutableStateFlow(StatsPeriod.MONTH)
    val selectedPeriod: StateFlow<StatsPeriod> = _selectedPeriod.asStateFlow()

    private val _dateFilter = MutableStateFlow<Pair<Long?, Long?>>(null to null)
    val dateFilter: StateFlow<Pair<Long?, Long?>> = _dateFilter.asStateFlow()

    private val _dashboardStats = MutableStateFlow(DashboardStats())
    val dashboardStats: StateFlow<DashboardStats> = _dashboardStats.asStateFlow()

    private val _weeklyStats = MutableStateFlow<List<WeeklyStat>>(emptyList())
    val weeklyStats: StateFlow<List<WeeklyStat>> = _weeklyStats.asStateFlow()

    private val _dailyStats = MutableStateFlow<List<DailyStat>>(emptyList())
    val dailyStats: StateFlow<List<DailyStat>> = _dailyStats.asStateFlow()

    private val _filteredDays = MutableStateFlow<List<DaySummary>>(emptyList())
    val filteredDays: StateFlow<List<DaySummary>> = _filteredDays.asStateFlow()

    val caloriesDailyGoal: StateFlow<Int> = settings.map { it.caloriesDailyGoal }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 2000)

    init {
        viewModelScope.launch {
            combine(
                observeMealHistory(),
                caloriesDailyGoal,
                _selectedPeriod,
                _dateFilter
            ) { items, goal, period, (filterStart, filterEnd) ->
                calculateHistory(items, goal, period, filterStart, filterEnd)
            }.collect { history ->
                _dashboardStats.value = history.dashboard
                _weeklyStats.value = history.weekly
                _dailyStats.value = history.daily
                _filteredDays.value = history.days
            }
        }
    }

    fun setPeriod(period: StatsPeriod) {
        _selectedPeriod.value = period
    }

    fun setDateFilter(start: Long?, end: Long?) {
        _dateFilter.value = start to end
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                CalorieHistoryViewModel(
                    container.calculateCalorieHistory,
                    container.observeMealHistory,
                    container.observeSettings
                )
            }
        }
    }
}
