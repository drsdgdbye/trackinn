package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.*
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.FoodSearchRequest
import pro.drsdgdbye.trackinn.domain.calorie.model.FoodFilter
import pro.drsdgdbye.trackinn.domain.calorie.usecase.GetProductUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.SearchProductsUseCase

class ProductSearchViewModel(search: SearchProductsUseCase, private val getProduct: GetProductUseCase) : ViewModel() {
    private val request = MutableStateFlow(FoodSearchRequest())
    val input = request.asStateFlow()
    val page = search(input).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun search(text: String) { request.update { it.copy(query = text, limit = 30) } }
    fun scope(filter: FoodFilter, dishes: Boolean, mealType: String?) {
        request.update { it.copy(filter = filter, dishes = dishes, mealType = mealType, limit = 30) }
    }
    fun more() { request.update { it.copy(limit = it.limit + 30) } }
    suspend fun savedProduct(id: Long) = getProduct(id)

    companion object {
        val Factory = viewModelFactory {
            initializer { ProductSearchViewModel(appContainer().searchProducts, appContainer().getProduct) }
        }
    }
}
