package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.DailyMeals
import pro.drsdgdbye.trackinn.domain.calorie.model.MealItem
import pro.drsdgdbye.trackinn.domain.calorie.model.startOfDay
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ChangeMealWeightUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.DeleteMealItemUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveDailyMealsUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.ObserveSettingsUseCase

class CalorieViewModel(
    private val deleteMealItem: DeleteMealItemUseCase,
    observeSettings: ObserveSettingsUseCase,
    observeDailyMeals: ObserveDailyMealsUseCase,
    private val changeMealWeight: ChangeMealWeightUseCase
) : ViewModel() {
    private val settings = observeSettings()

    val caloriesDailyGoal = settings.map { it.caloriesDailyGoal }.distinctUntilChanged()
    val progressBarColor = settings.map { it.progressBarColor }.distinctUntilChanged()
    val approachingGoalColor = settings.map { it.approachingGoalColor }.distinctUntilChanged()
    val exceedingGoalColor = settings.map { it.exceedingGoalColor }.distinctUntilChanged()

    private val _today = MutableStateFlow(startOfDay(System.currentTimeMillis()))
    val today: StateFlow<Long> = _today

    @OptIn(ExperimentalCoroutinesApi::class)
    val meals: StateFlow<DailyMeals> = _today.flatMapLatest { day ->
        observeDailyMeals(day)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyMeals())

    fun updateItem(item: MealItem, newWeight: Int) {
        viewModelScope.launch {
            changeMealWeight(item, newWeight)
        }
    }

    fun deleteItem(itemId: Long) {
        viewModelScope.launch {
            deleteMealItem(itemId)
        }
    }

    fun refreshToday() {
        _today.value = startOfDay(System.currentTimeMillis())
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                CalorieViewModel(
                    container.deleteMealItem,
                    container.observeSettings,
                    container.observeDailyMeals,
                    container.changeMealWeight
                )
            }
        }
    }
}
