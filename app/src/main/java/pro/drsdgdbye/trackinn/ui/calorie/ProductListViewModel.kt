package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.Product
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveCategoriesUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.SearchProductsUseCase

data class CatalogFilter(val query: String = "", val category: String? = null, val recent: Boolean = true)
data class CatalogPage(val filter: CatalogFilter, val products: List<Product>, val more: Boolean)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProductListViewModel(search: SearchProductsUseCase, observeCategories: ObserveCategoriesUseCase) : ViewModel() {
    private val request = MutableStateFlow(CatalogFilter() to 40)
    val input = request.asStateFlow()
    val categories = observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val page = request.flatMapLatest { (filter, limit) ->
        if (filter.query.isNotBlank()) delay(180)
        search(filter.query, limit + 1, filter.category, filter.recent).map {
            CatalogPage(filter, it.take(limit), it.size > limit)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun filter(value: CatalogFilter) { request.value = value to 40 }
    fun more() { request.update { it.first to it.second + 40 } }

    companion object {
        val Factory = viewModelFactory {
            initializer { ProductListViewModel(appContainer().searchProducts, appContainer().observeCategories) }
        }
    }
}
