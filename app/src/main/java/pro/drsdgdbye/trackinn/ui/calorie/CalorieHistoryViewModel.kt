package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.usecase.*
import pro.drsdgdbye.trackinn.domain.settings.usecase.ObserveSettingsUseCase
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod

class CalorieHistoryViewModel(
    calculateHistory: CalculateCalorieHistoryUseCase,
    observeMealHistory: ObserveMealHistoryUseCase,
    observeSettings: ObserveSettingsUseCase
) : ViewModel() {
    private val period = MutableStateFlow(StatsPeriod.MONTH)
    private val filter = MutableStateFlow<Pair<Long?, Long?>>(null to null)
    private val today = flow {
        while (true) {
            emit(LocalDate.now())
            delay(30_000)
        }
    }.distinctUntilChanged()
    val dateFilter = filter.asStateFlow()
    val history = combine(
        observeMealHistory(), observeSettings().map { it.caloriesDailyGoal to it.macroGoal }.distinctUntilChanged(), period, filter, today
    ) { items, (goal, macros), selected, (start, end), date ->
        calculateHistory(items, goal, selected, start, end, macros, date)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setPeriod(value: StatsPeriod) { period.value = value }
    fun setDateFilter(start: Long?, end: Long?) { filter.value = start to end }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                CalorieHistoryViewModel(container.calculateCalorieHistory, container.observeMealHistory, container.observeSettings)
            }
        }
    }
}
