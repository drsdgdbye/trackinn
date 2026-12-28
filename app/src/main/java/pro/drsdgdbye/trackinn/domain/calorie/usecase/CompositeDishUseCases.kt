package pro.drsdgdbye.trackinn.domain.calorie.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.CompositeDishRepository

class ObserveDishesUseCase(private val repository: CompositeDishRepository) {
    operator fun invoke(): Flow<List<Recipe>> = repository.recipes()
}

class GetDishUseCase(private val repository: CompositeDishRepository) {
    suspend operator fun invoke(id: Long): Recipe? = repository.recipes(id).first().singleOrNull()
}

sealed interface DishSaveResult {
    data class Saved(val id: Long) : DishSaveResult
    enum class Error : DishSaveResult { NAME, INGREDIENTS, QUANTITY, PRODUCT, WEIGHT, DUPLICATE, STORAGE }
}

class SaveDishUseCase(private val repository: CompositeDishRepository) {
    suspend operator fun invoke(recipe: Recipe): DishSaveResult {
        val dish = recipe.dish.copy(name = recipe.dish.name.trim())
        if (dish.name.isEmpty()) return DishSaveResult.Error.NAME
        if (recipe.ingredients.isEmpty()) return DishSaveResult.Error.INGREDIENTS
        if (recipe.ingredients.any { it.product == null }) return DishSaveResult.Error.PRODUCT
        if (recipe.ingredients.any { !it.portion.valid }) return DishSaveResult.Error.QUANTITY
        if (!Portion(dish.cookedWeightGrams).valid) return DishSaveResult.Error.WEIGHT
        val creating = dish.id == 0L
        val ingredients = recipe.ingredients.mapIndexed { index, row ->
            CompositeDishIngredient(dishId = dish.id, productId = row.product?.id, quantity = row.grams, position = index,
                pieceSize = row.pieceSize, pieceCount = row.pieceCount)
        }
        val existing = repository.getByName(dish.name)
        if (existing != null && existing.id != dish.id) return DishSaveResult.Error.DUPLICATE
        if (creating) return DishSaveResult.Saved(repository.create(dish, ingredients))
        repository.update(dish, ingredients)
        return DishSaveResult.Saved(dish.id)
    }
}

class DeleteDishUseCase(private val repository: CompositeDishRepository) {
    suspend operator fun invoke(dish: CompositeDish) =
        repository.delete(dish)
}
