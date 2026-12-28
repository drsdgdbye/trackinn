package pro.drsdgdbye.trackinn.domain.calorie.usecase

import pro.drsdgdbye.trackinn.domain.calorie.model.MealItem
import pro.drsdgdbye.trackinn.domain.calorie.model.Portion
import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository

class UpdateMealItemUseCase(private val mealRepository: MealRepository) {
    suspend operator fun invoke(item: MealItem, name: String, quantity: Portion) {
        if (!quantity.valid || quantity.size != item.pieceSize || name.isBlank()) return
        val updated = item.resized(quantity.amount, quantity.count)
        mealRepository.updateItem(updated.copy(name = name.trim()))
    }
}
