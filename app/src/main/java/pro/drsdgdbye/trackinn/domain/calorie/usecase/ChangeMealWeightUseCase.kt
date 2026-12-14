package pro.drsdgdbye.trackinn.domain.calorie.usecase

import pro.drsdgdbye.trackinn.domain.calorie.model.MealItem
import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository

class ChangeMealWeightUseCase(private val mealRepository: MealRepository) {
    suspend operator fun invoke(item: MealItem, newWeight: Int) {
        if (newWeight <= 0) return
        mealRepository.updateItem(item.resized(newWeight))
    }
}
