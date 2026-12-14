package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.Product
import pro.drsdgdbye.trackinn.domain.calorie.usecase.CreateProductUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.DeleteProductUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.GetProductUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.UpdateProductUseCase

class ProductEditorViewModel(
    private val getProduct: GetProductUseCase,
    private val createProduct: CreateProductUseCase,
    private val updateProduct: UpdateProductUseCase,
    private val deleteProductUseCase: DeleteProductUseCase
) : ViewModel() {

    val name = MutableStateFlow("")
    val category = MutableStateFlow("")
    val unit = MutableStateFlow("GRAM")
    val calories = MutableStateFlow("")
    val protein = MutableStateFlow("")
    val fat = MutableStateFlow("")
    val carbs = MutableStateFlow("")

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded

    private var productId: Long = -1

    fun loadProduct(id: Long) {
        if (id <= 0 || _isLoaded.value) return
        productId = id
        viewModelScope.launch {
            val product = getProduct(id) ?: return@launch
            name.value = product.name
            category.value = product.category ?: ""
            unit.value = product.unit
            calories.value = product.caloriesPer100.toString()
            protein.value = product.proteinPer100.toString()
            fat.value = product.fatPer100.toString()
            carbs.value = product.carbsPer100.toString()
            _isLoaded.value = true
        }
    }

    fun saveProduct(onSuccess: () -> Unit) {
        val n = name.value.trim()
        val cal = calories.value.toIntOrNull() ?: return
        if (n.isBlank()) return

        viewModelScope.launch {
            val product = Product(
                id = if (productId > 0) productId else 0,
                name = n,
                category = category.value.ifBlank { null },
                unit = unit.value,
                caloriesPer100 = cal,
                proteinPer100 = protein.value.toIntOrNull() ?: 0,
                fatPer100 = fat.value.toIntOrNull() ?: 0,
                carbsPer100 = carbs.value.toIntOrNull() ?: 0,
                lastModified = System.currentTimeMillis()
            )
            if (productId > 0) updateProduct(product)
            else createProduct(product)
            onSuccess()
        }
    }

    fun deleteProduct(onSuccess: () -> Unit) {
        if (productId <= 0) return
        viewModelScope.launch {
            val product = getProduct(productId) ?: return@launch
            deleteProductUseCase(product)
            onSuccess()
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                ProductEditorViewModel(
                    container.getProduct,
                    container.createProduct,
                    container.updateProduct,
                    container.deleteProduct
                )
            }
        }
    }
}
