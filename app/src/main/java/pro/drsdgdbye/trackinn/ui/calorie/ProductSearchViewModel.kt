package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.Product
import pro.drsdgdbye.trackinn.domain.calorie.usecase.GetProductUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.SearchProductsUseCase

data class ProductPage(val query: String = "", val limit: Int = 30, val products: List<Product> = emptyList(), val loading: Boolean = false)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProductSearchViewModel(
    search: SearchProductsUseCase,
    private val getProduct: GetProductUseCase
) : ViewModel() {
    private val request = MutableStateFlow(ProductPage())
    val page = request.flatMapLatest { page ->
        flow {
            emit(page.copy(loading = page.query.isNotBlank()))
            if (page.query.isNotBlank()) {
                delay(200)
                emitAll(search(page.query, page.limit + 1).map { page.copy(products = it) })
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProductPage())
    val input = request.asStateFlow()

    fun search(text: String) { request.value = ProductPage(text) }
    fun more() { request.update { it.copy(limit = it.limit + 30) } }

    suspend fun savedProduct(id: Long) = getProduct(id)

    companion object {
        val Factory = viewModelFactory {
            initializer { ProductSearchViewModel(appContainer().searchProducts, appContainer().getProduct) }
        }
    }
}
