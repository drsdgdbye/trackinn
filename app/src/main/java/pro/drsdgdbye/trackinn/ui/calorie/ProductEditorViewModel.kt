package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.usecase.*

class ProductEditorViewModel(
    private val getProduct: GetProductUseCase,
    private val saveProduct: SaveProductUseCase,
    private val deleteProduct: DeleteProductUseCase,
    private val countDishes: CountProductDishesUseCase,
    observeCategories: ObserveCategoriesUseCase
) : ViewModel() {
    val categories = observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private var original: Product? = null
    private var initial: ProductDraft? = null
    private val current = MutableStateFlow<ProductDraft?>(null)
    val draft = current.asStateFlow()
    val busy = MutableStateFlow(false)
    val failed = MutableStateFlow(false)
    val duplicate = MutableStateFlow<Long?>(null)
    val usages = MutableStateFlow<Int?>(null)
    val attempted = MutableStateFlow(false)
    val savedId = MutableStateFlow<Long?>(null)
    val editing get() = original != null

    fun load(id: Long, seed: ProductDraft = ProductDraft()) {
        if ((initial != null && id <= 0) || original?.id == id) return
        runOperation {
            original = if (id > 0) requireNotNull(getProduct(id)) else null
            initial = original?.let(::ProductDraft) ?: seed
            current.value = initial?.let { if (original != null && it.barcode.isBlank() && seed.barcode.isNotBlank()) it.copy(barcode = seed.barcode) else it }
            attempted.value = false
            duplicate.value = null
        }
    }

    fun edit(next: ProductDraft) {
        if (busy.value) return
        current.value = next
        failed.value = false
        duplicate.value = null
    }

    fun changed() = initial != current.value

    fun save() {
        val value = current.value ?: return
        attempted.value = true
        runOperation {
            when (val result = saveProduct(original?.id ?: 0L, value)) {
                is ProductSaveResult.Saved -> savedId.value = result.id
                is ProductSaveResult.Duplicate -> duplicate.value = result.id
                is ProductSaveResult.Invalid -> Unit
            }
        }
    }

    fun requestDelete() = runOperation { usages.value = countDishes(requireNotNull(original).id) }
    fun delete() = runOperation {
        usages.value = null
        deleteProduct(requireNotNull(original))
        savedId.value = 0L
    }

    private fun runOperation(block: suspend () -> Unit) {
        if (busy.value || savedId.value != null) return
        busy.value = true
        failed.value = false
        viewModelScope.launch {
            try { block() } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed.value = true }
            finally { busy.value = false }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { with(appContainer()) { ProductEditorViewModel(getProduct, saveProduct, deleteProduct, countProductDishes, observeCategories) } }
        }
    }
}
