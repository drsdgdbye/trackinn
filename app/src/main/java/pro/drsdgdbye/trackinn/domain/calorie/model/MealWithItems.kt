package pro.drsdgdbye.trackinn.domain.calorie.model

data class MealWithItems(
    val meal: Meal,
    val items: List<MealItem>
) {
    val totalCalories = items.sumOf { it.calories }
}

data class MealItemWithDate(val item: MealItem, val date: Long)

data class DailyMeals(val meals: List<MealWithItems> = emptyList()) {
    val totals = Nutrients(
        meals.sumOf { it.totalCalories },
        meals.sumOf { meal -> meal.items.sumOf { it.protein } },
        meals.sumOf { meal -> meal.items.sumOf { it.fat } },
        meals.sumOf { meal -> meal.items.sumOf { it.carbs } }
    )
}
