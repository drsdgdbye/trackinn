package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.FoodSearchRequest
import pro.drsdgdbye.trackinn.domain.calorie.usecase.SearchProductsUseCase
import kotlinx.coroutines.flow.MutableStateFlow

class DishListViewModel(search: SearchProductsUseCase) : ViewModel() {
    val request = MutableStateFlow(FoodSearchRequest(products = false, dishes = true, catalog = true, limit = Int.MAX_VALUE))
    val page = search(request).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    companion object {
        val Factory = viewModelFactory {
            initializer { DishListViewModel(appContainer().searchProducts) }
        }
    }
}
