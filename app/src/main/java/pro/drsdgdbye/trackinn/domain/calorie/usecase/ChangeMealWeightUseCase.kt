package pro.drsdgdbye.trackinn.domain.calorie.usecase

import pro.drsdgdbye.trackinn.domain.calorie.model.MealItem
import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository

class ChangeMealWeightUseCase(private val mealRepository: MealRepository) {
    suspend operator fun invoke(item: MealItem, newWeight: Int) {
        if (newWeight <= 0) return
        val newCalories = if (item.weight > 0) {
            (item.calories.toLong() * newWeight / item.weight).toInt()
        } else item.calories
        val newProtein = (item.proteinPer100.toLong() * newWeight / 100).toInt()
        val newFat = (item.fatPer100.toLong() * newWeight / 100).toInt()
        val newCarbs = (item.carbsPer100.toLong() * newWeight / 100).toInt()
        mealRepository.updateItem(
            item.copy(
                weight = newWeight,
                calories = newCalories,
                protein = newProtein,
                fat = newFat,
                carbs = newCarbs
            )
        )
    }
}
