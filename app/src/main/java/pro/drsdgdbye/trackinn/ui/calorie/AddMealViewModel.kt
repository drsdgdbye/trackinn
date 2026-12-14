package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.Product
import pro.drsdgdbye.trackinn.domain.calorie.model.SearchResult
import pro.drsdgdbye.trackinn.domain.calorie.usecase.AddMealItemUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.CreateProductUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.GetProductUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.SearchDishesUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.SearchProductsUseCase

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AddMealViewModel(
    searchProducts: SearchProductsUseCase,
    private val getProduct: GetProductUseCase,
    private val createProductUseCase: CreateProductUseCase,
    searchDishes: SearchDishesUseCase,
    private val addMealItem: AddMealItemUseCase
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    val searchResults: StateFlow<List<SearchResult>> = searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isBlank()) flowOf(emptyList())
            else {
                val products = searchProducts(query)
                val dishes = searchDishes(query)
                kotlinx.coroutines.flow.combine(products, dishes) { p, d ->
                    p.map { SearchResult.Product(it) } + d.map { SearchResult.Dish(it) }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    suspend fun createProduct(
        name: String,
        category: String?,
        unit: String,
        caloriesPer100: Int,
        proteinPer100: Int,
        fatPer100: Int,
        carbsPer100: Int
    ): SearchResult.Product {
        val id = createProductUseCase(
            Product(
                name = name,
                category = category,
                unit = unit,
                caloriesPer100 = caloriesPer100,
                proteinPer100 = proteinPer100,
                fatPer100 = fatPer100,
                carbsPer100 = carbsPer100
            )
        )
        val product = getProduct(id)!!
        return SearchResult.Product(product)
    }

    fun addItem(mealType: String, date: Long, item: SearchResult, weight: Int, onDone: () -> Unit) {
        viewModelScope.launch {
            addMealItem(mealType, date, item, weight)
            onDone()
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                AddMealViewModel(
                    container.searchProducts,
                    container.getProduct,
                    container.createProduct,
                    container.searchDishes,
                    container.addMealItem
                )
            }
        }
    }
}
