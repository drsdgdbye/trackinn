package pro.drsdgdbye.trackinn.domain.calorie.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import pro.drsdgdbye.trackinn.domain.calorie.model.DailyMeals
import pro.drsdgdbye.trackinn.domain.calorie.model.MealWithItems
import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository

class ObserveDailyMealsUseCase(private val repository: MealRepository) {
    operator fun invoke(day: Long): Flow<DailyMeals> =
        combine(repository.getMealsByDate(day), repository.getItemsByDate(day)) { meals, items ->
            val byMeal = items.groupBy { it.mealId }
            DailyMeals(meals.map { MealWithItems(it, byMeal[it.id].orEmpty()) })
        }
}
