package pro.drsdgdbye.trackinn.domain.calorie.usecase

import pro.drsdgdbye.trackinn.domain.calorie.model.MealItem
import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository

class UpdateMealItemUseCase(private val mealRepository: MealRepository) {
    suspend operator fun invoke(item: MealItem, name: String, newWeight: Int) {
        if (newWeight <= 0 || name.isBlank()) return
        val updated = if (newWeight == item.weight) item else item.resized(newWeight)
        mealRepository.updateItem(updated.copy(name = name.trim()))
    }
}
