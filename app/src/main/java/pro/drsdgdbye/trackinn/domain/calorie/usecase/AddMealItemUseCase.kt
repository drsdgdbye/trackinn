package pro.drsdgdbye.trackinn.domain.calorie.usecase

import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.*

class AddMealItemUseCase(
    private val productRepository: ProductRepository,
    private val dishRepository: CompositeDishRepository,
    private val mealRepository: MealRepository
) {
    suspend operator fun invoke(mealType: String, date: Long, item: SearchResult, weight: Int) {
        val mealId = mealRepository.getOrCreateMeal(date, mealType)
        when (item) {
            is SearchResult.Product -> {
                val product = item.product
                val calories = (weight * product.caloriesPer100 / 100.0).toInt()
                val protein = (weight * product.proteinPer100 / 100.0).toInt()
                val fat = (weight * product.fatPer100 / 100.0).toInt()
                val carbs = (weight * product.carbsPer100 / 100.0).toInt()
                mealRepository.addItem(
                    MealItem(
                        mealId = mealId,
                        productId = product.id,
                        name = product.name,
                        weight = weight,
                        calories = calories,
                        proteinPer100 = product.proteinPer100,
                        fatPer100 = product.fatPer100,
                        carbsPer100 = product.carbsPer100,
                        protein = protein,
                        fat = fat,
                        carbs = carbs
                    )
                )
            }
            is SearchResult.Dish -> {
                val dish = item.dish
                val ingredients = dishRepository.getIngredientsList(dish.id)
                if (ingredients.isNotEmpty() && dish.cookedWeightGrams > 0) {
                    val productIds = ingredients.map { it.productId }.filterNotNull().distinct()
                    val productMap = productIds.associateWith { id ->
                        productRepository.getById(id)
                    }
                    val ingredientNutrients = ingredients.mapNotNull { entity ->
                        val product = productMap[entity.productId] ?: return@mapNotNull null
                        NutrientCalculation.IngredientNutrients(
                            quantity = entity.quantity,
                            caloriesPer100 = product.caloriesPer100,
                            proteinPer100 = product.proteinPer100,
                            fatPer100 = product.fatPer100,
                            carbsPer100 = product.carbsPer100
                        )
                    }
                    val totalNutrients = NutrientCalculation.totals(ingredientNutrients)
                    val caloriesPerGram = totalNutrients.calories.toFloat() / dish.cookedWeightGrams
                    val proteinPerGram = totalNutrients.protein.toFloat() / dish.cookedWeightGrams
                    val fatPerGram = totalNutrients.fat.toFloat() / dish.cookedWeightGrams
                    val carbsPerGram = totalNutrients.carbs.toFloat() / dish.cookedWeightGrams
                    val calories = (weight * caloriesPerGram).toInt()
                    val protein = (weight * proteinPerGram).toInt()
                    val fat = (weight * fatPerGram).toInt()
                    val carbs = (weight * carbsPerGram).toInt()
                    val proteinPer100 = (totalNutrients.protein.toLong() * 100 / dish.cookedWeightGrams).toInt()
                    val fatPer100 = (totalNutrients.fat.toLong() * 100 / dish.cookedWeightGrams).toInt()
                    val carbsPer100 = (totalNutrients.carbs.toLong() * 100 / dish.cookedWeightGrams).toInt()
                    mealRepository.addItem(
                        MealItem(
                            mealId = mealId,
                            compositeDishId = dish.id,
                            name = dish.name,
                            weight = weight,
                            calories = calories,
                            proteinPer100 = proteinPer100,
                            fatPer100 = fatPer100,
                            carbsPer100 = carbsPer100,
                            protein = protein,
                            fat = fat,
                            carbs = carbs
                        )
                    )
                }
            }
        }
    }
}
