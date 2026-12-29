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

data class DishDraft(
    val id: Long = 0, val name: String = "", val type: String = "MAIN", val weight: String = "",
    val ingredients: List<Ingredient> = emptyList()
) {
    val recipe = Recipe(CompositeDish(id, name, type, weight.positiveAmount(4) ?: 0.0), ingredients)
}

class DishEditorViewModel(
    private val getDish: GetDishUseCase,
    private val saveDish: SaveDishUseCase,
    private val deleteDish: DeleteDishUseCase
) : ViewModel() {
    private var initial: DishDraft? = null
    private val current = MutableStateFlow<DishDraft?>(null)
    val draft = current.asStateFlow()
    val busy = MutableStateFlow(false)
    val error = MutableStateFlow<DishSaveResult.Error?>(null)
    var pendingCorrection: Pair<Product, Portion>? = null

    fun refreshProduct(product: Product) {
        fun DishDraft.refresh() = copy(ingredients = ingredients.map {
            if (it.product?.id == product.id) it.copy(product = product) else it
        })
        initial = initial?.refresh()
        current.value = current.value?.refresh()
    }

    fun load(id: Long) {
        if (initial != null || busy.value) return
        runOperation {
            val recipe = if (id > 0) requireNotNull(getDish(id)) else null
            initial = recipe?.let {
                DishDraft(id, it.dish.name, it.dish.dishType, it.dish.cookedWeightGrams.decimalText(), it.ingredients)
            } ?: DishDraft()
            current.value = initial
        }
    }

    fun changed() = initial != current.value

    fun edit(value: DishDraft) {
        if (busy.value) return
        current.value = value
        error.value = null
    }

    fun save(onSaved: (Long) -> Unit) {
        val value = current.value ?: return
        runOperation {
            when (val result = saveDish(value.recipe)) {
                is DishSaveResult.Error -> error.value = result
                is DishSaveResult.Saved -> {
                    initial = value
                    onSaved(result.id)
                }
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val dish = initial?.recipe?.dish ?: return
        runOperation { deleteDish(dish); onDeleted() }
    }

    private fun runOperation(operation: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        error.value = null
        viewModelScope.launch {
            try {
                operation()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error.value = DishSaveResult.Error.STORAGE
            } finally {
                busy.value = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { with(appContainer()) { DishEditorViewModel(getDish, saveDish, deleteDish) } }
        }
    }
}
