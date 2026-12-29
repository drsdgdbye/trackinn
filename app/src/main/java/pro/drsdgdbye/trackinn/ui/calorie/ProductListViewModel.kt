package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.Dispatchers
import pro.drsdgdbye.trackinn.domain.calorie.usecase.CheckProductCatalogUseCase
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.FoodSearchRequest
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveCategoriesUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.SearchProductsUseCase

data class CatalogFilter(val query: String = "", val category: String? = null, val recent: Boolean = true)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProductListViewModel(search: SearchProductsUseCase, observeCategories: ObserveCategoriesUseCase,
                           checkCatalog: CheckProductCatalogUseCase) : ViewModel() {
    val issues = checkCatalog().flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    private val request = MutableStateFlow(CatalogFilter() to 40)
    val input = request.asStateFlow()
    val categories = observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val searches = request.map { (filter, limit) ->
        FoodSearchRequest(filter.query, limit, category = filter.category, recent = filter.recent, catalog = true)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FoodSearchRequest(limit = 40, recent = true, catalog = true))
    val page = search(searches).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun filter(value: CatalogFilter) { request.value = value to 40 }
    fun more() { request.update { it.first to it.second + 40 } }

    companion object {
        val Factory = viewModelFactory {
            initializer { with(appContainer()) { ProductListViewModel(searchProducts, observeCategories, checkProductCatalog) } }
        }
    }
}
