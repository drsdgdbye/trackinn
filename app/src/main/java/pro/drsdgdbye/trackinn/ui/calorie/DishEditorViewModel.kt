package pro.drsdgdbye.trackinn.ui.calorie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.CompositeDish
import pro.drsdgdbye.trackinn.domain.calorie.model.CompositeDishIngredient
import pro.drsdgdbye.trackinn.domain.calorie.model.NutrientCalculation
import pro.drsdgdbye.trackinn.domain.calorie.model.Nutrients
import pro.drsdgdbye.trackinn.domain.calorie.model.Product
import pro.drsdgdbye.trackinn.domain.calorie.usecase.CreateProductUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.DeleteDishUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.DishSaveResult
import pro.drsdgdbye.trackinn.domain.calorie.usecase.GetDishIngredientsUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.GetDishUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.GetProductUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveProductsUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.SaveDishUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.SearchProductsUseCase

data class IngredientRow(
    val id: Long = 0,
    val productId: Long? = null,
    val productName: String = "",
    val quantity: Int = 0,
    val position: Int = 0
)

private data class DishSnapshot(
    val name: String,
    val type: String,
    val cookedWeight: String,
    val ingredients: List<IngredientRow>
)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DishEditorViewModel(
    private val getDish: GetDishUseCase,
    private val saveDishUseCase: SaveDishUseCase,
    private val deleteDishUseCase: DeleteDishUseCase,
    private val getDishIngredients: GetDishIngredientsUseCase,
    searchProducts: SearchProductsUseCase,
    private val observeProducts: ObserveProductsUseCase,
    private val getProduct: GetProductUseCase,
    private val createProduct: CreateProductUseCase
) : ViewModel() {

    val dishName = MutableStateFlow("")
    val dishType = MutableStateFlow("MAIN")
    val cookedWeight = MutableStateFlow("")
    val ingredients = MutableStateFlow<List<IngredientRow>>(emptyList())
    val isLoaded = MutableStateFlow(false)
    val dishNameError = MutableStateFlow(false)

    private val productSearchQuery = MutableStateFlow("")

    val productSearchResults: StateFlow<List<Product>> = productSearchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isBlank()) flowOf(emptyList())
            else searchProducts(query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProducts = MutableStateFlow<List<Product>>(emptyList())

    private var initialSnapshot: DishSnapshot? = null

    fun markInitialState() {
        initialSnapshot = currentSnapshot()
    }

    fun hasUnsavedChanges(): Boolean {
        val initial = initialSnapshot ?: return true
        return initial != currentSnapshot()
    }

    fun markSaved() {
        initialSnapshot = currentSnapshot()
    }

    private fun currentSnapshot() = DishSnapshot(
        name = dishName.value,
        type = dishType.value,
        cookedWeight = cookedWeight.value,
        ingredients = ingredients.value
    )

    // КБЖУ блюда на 100 г готового блюда — пересчитывается реактивно при
    // изменении веса, ингредиентов или каталога продуктов (включая новые продукты)
    val dishNutrients: StateFlow<Nutrients> = combine(
        cookedWeight,
        ingredients,
        allProducts
    ) { weightText, rows, products ->
        val weight = weightText.toIntOrNull() ?: 0
        val productMap = products.associateBy { it.id }
        val ingredientNutrients = rows.mapNotNull { row ->
            val product = productMap[row.productId] ?: return@mapNotNull null
            if (row.quantity <= 0) return@mapNotNull null
            NutrientCalculation.IngredientNutrients(
                quantity = row.quantity,
                caloriesPer100 = product.caloriesPer100,
                proteinPer100 = product.proteinPer100,
                fatPer100 = product.fatPer100,
                carbsPer100 = product.carbsPer100
            )
        }
        NutrientCalculation.per100(ingredientNutrients, weight)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Nutrients(0, 0, 0, 0))

    init {
        loadAllProducts()
    }

    private fun loadAllProducts() {
        viewModelScope.launch {
            observeProducts().collect { allProducts.value = it }
        }
    }

    fun setProductSearchQuery(query: String) {
        productSearchQuery.value = query
    }

    fun loadDish(dishId: Long) {
        if (dishId <= 0) {
            isLoaded.value = true
            markInitialState()
            return
        }
        viewModelScope.launch {
            val dish = getDish(dishId) ?: return@launch
            val ingredientEntities = getDishIngredients(dishId)
            val productIds = ingredientEntities.map { it.productId }.filterNotNull().distinct()
            val productMap = productIds.associateWith { id ->
                getProduct(id)
            }
            dishName.value = dish.name
            dishType.value = dish.dishType
            cookedWeight.value = dish.cookedWeightGrams.toString()
            ingredients.value = ingredientEntities.map { entity ->
                IngredientRow(
                    id = entity.id,
                    productId = entity.productId,
                    productName = productMap[entity.productId]?.name ?: "Неизвестный",
                    quantity = entity.quantity,
                    position = entity.position
                )
            }
            isLoaded.value = true
            markInitialState()
        }
    }

    fun addIngredient(product: Product) {
        val current = ingredients.value.toMutableList()
        val position = current.size
        current.add(
            IngredientRow(
                productId = product.id,
                productName = product.name,
                quantity = 100,
                position = position
            )
        )
        ingredients.value = current
        productSearchQuery.value = ""
    }

    fun createProductAndAdd(name: String, calories: Int, protein: Int, fat: Int, carbs: Int) {
        viewModelScope.launch {
            val id = createProduct(
                Product(
                    name = name,
                    unit = "GRAM",
                    caloriesPer100 = calories,
                    proteinPer100 = protein,
                    fatPer100 = fat,
                    carbsPer100 = carbs
                )
            )
            addIngredient(
                Product(
                    id = id,
                    name = name,
                    unit = "GRAM",
                    caloriesPer100 = calories,
                    proteinPer100 = protein,
                    fatPer100 = fat,
                    carbsPer100 = carbs
                )
            )
        }
    }

    fun updateIngredientQuantity(index: Int, quantity: Int) {
        val current = ingredients.value.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(quantity = quantity)
            ingredients.value = current
        }
    }

    fun removeIngredient(index: Int) {
        val current = ingredients.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            current.forEachIndexed { i, row ->
                current[i] = row.copy(position = i)
            }
            ingredients.value = current
        }
    }

    fun saveDish(onSuccess: (Long) -> Unit) = persistDish(0, onSuccess)

    fun updateDish(dishId: Long, onSuccess: () -> Unit) = persistDish(dishId) { onSuccess() }

    private fun persistDish(dishId: Long, onSuccess: (Long) -> Unit) {
        val weight = cookedWeight.value.toIntOrNull() ?: return
        val dish = CompositeDish(dishId, dishName.value.trim(), dishType.value, weight)
        val rows = ingredients.value.mapIndexed { index, row ->
            CompositeDishIngredient(row.id, dishId, row.productId, row.quantity, index)
        }
        viewModelScope.launch {
            when (val result = saveDishUseCase(dish, rows)) {
                DishSaveResult.Invalid -> return@launch
                DishSaveResult.DuplicateName -> dishNameError.value = true
                is DishSaveResult.Saved -> {
                    markSaved()
                    onSuccess(result.id)
                }
            }
        }
    }

    fun deleteDish(dishId: Long, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val dish = getDish(dishId) ?: return@launch
            deleteDishUseCase(dish)
            onSuccess()
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                DishEditorViewModel(
                    container.getDish,
                    container.saveDish,
                    container.deleteDish,
                    container.getDishIngredients,
                    container.searchProducts,
                    container.observeProducts,
                    container.getProduct,
                    container.createProduct
                )
            }
        }
    }
}
