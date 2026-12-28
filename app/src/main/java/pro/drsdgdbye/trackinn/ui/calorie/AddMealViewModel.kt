package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.Food
import pro.drsdgdbye.trackinn.domain.calorie.model.Portion
import pro.drsdgdbye.trackinn.domain.calorie.usecase.AddMealItemUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveDishesUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveRecentMealItemsUseCase

class AddMealViewModel(observeDishes: ObserveDishesUseCase, private val addMealItem: AddMealItemUseCase,
                       observeRecent: ObserveRecentMealItemsUseCase) : ViewModel() {
    val recent = observeRecent().flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recipes = observeDishes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val selected = MutableStateFlow<Food?>(null)
    val saving = MutableStateFlow(false)
    val failed = MutableStateFlow(false)

    var lastPortion: Portion? = null
        private set

    fun select(food: Food?, portion: Portion? = null) {
        if (!saving.value) {
            lastPortion = portion
            failed.value = false
            selected.value = food
        }
    }

    fun addItem(mealType: String, date: Long, portion: Portion, onDone: () -> Unit) {
        val food = selected.value ?: return
        if (saving.value) return
        saving.value = true
        viewModelScope.launch {
            try {
                addMealItem(mealType, date, food, portion)
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed.value = true
            } finally {
                saving.value = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { with(appContainer()) { AddMealViewModel(observeDishes, addMealItem, observeRecentMealItems) } }
        }
    }
}
