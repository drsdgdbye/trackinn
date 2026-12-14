package pro.drsdgdbye.trackinn.domain.calorie.usecase

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.CompositeDishRepository

class ObserveDishesUseCase(private val repository: CompositeDishRepository) {
    operator fun invoke(): Flow<List<CompositeDish>> =
        repository.getAll()
}

class SearchDishesUseCase(private val repository: CompositeDishRepository) {
    operator fun invoke(query: String): Flow<List<CompositeDish>> =
        repository.search(query)
}

class GetDishUseCase(private val repository: CompositeDishRepository) {
    suspend operator fun invoke(id: Long): CompositeDish? =
        repository.getById(id)
}

sealed interface DishSaveResult {
    data class Saved(val id: Long) : DishSaveResult
    data object DuplicateName : DishSaveResult
    data object Invalid : DishSaveResult
}

class SaveDishUseCase(private val repository: CompositeDishRepository) {
    suspend operator fun invoke(dish: CompositeDish, ingredients: List<CompositeDishIngredient>): DishSaveResult {
        val creating = dish.id == 0L
        if (dish.name.isBlank() || dish.cookedWeightGrams <= 0 || (creating && ingredients.isEmpty())) {
            return DishSaveResult.Invalid
        }
        val existing = repository.getByName(dish.name)
        if (existing != null && existing.id != dish.id) return DishSaveResult.DuplicateName
        if (creating) return DishSaveResult.Saved(repository.create(dish, ingredients))
        repository.update(dish, ingredients)
        return DishSaveResult.Saved(dish.id)
    }
}

class DeleteDishUseCase(private val repository: CompositeDishRepository) {
    suspend operator fun invoke(dish: CompositeDish) =
        repository.delete(dish)
}

class GetDishIngredientsUseCase(private val repository: CompositeDishRepository) {
    suspend operator fun invoke(dishId: Long): List<CompositeDishIngredient> =
        repository.getIngredientsList(dishId)
}
