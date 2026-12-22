package pro.drsdgdbye.trackinn.domain.calorie.usecase

import pro.drsdgdbye.trackinn.domain.calorie.model.Food
import pro.drsdgdbye.trackinn.domain.calorie.model.MealItem
import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository

class AddMealItemUseCase(private val repository: MealRepository) {
    suspend operator fun invoke(mealType: String, date: Long, food: Food, grams: Int) {
        val recent = food.previousPortion
        require(grams > 0)
        if (recent != null) {
            val item = if (grams == recent.weight) recent else recent.resized(grams)
            repository.addItem(item.copy(id = 0, mealId = repository.getOrCreateMeal(date, mealType)))
            return
        }
        val portion = requireNotNull(food.portion(grams))
        val base = requireNotNull(food.portion(100))
        repository.addItem(MealItem(
            mealId = repository.getOrCreateMeal(date, mealType), productId = food.productId,
            compositeDishId = food.dishId, name = food.name, weight = grams, calories = portion.calories,
            milliliters = food.milliliters,
            protein = portion.protein, fat = portion.fat, carbs = portion.carbs,
            proteinPer100 = base.protein, fatPer100 = base.fat, carbsPer100 = base.carbs
        ))
    }
}
