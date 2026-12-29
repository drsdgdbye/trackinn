package pro.drsdgdbye.trackinn.domain.calorie.model

import kotlin.math.abs

enum class NutritionIssue { MISMATCH, LARGE_MISMATCH, EXCESS_MASS }

class NutritionCheck(val nutrients: Nutrients, unit: String) {
    val mass = nutrients.protein + nutrients.fat + nutrients.carbs
    val energy = nutrients.protein * 4 + nutrients.fat * 9 + nutrients.carbs * 4
    val difference = abs(energy - nutrients.calories)
    val percent = if (nutrients.calories > 0) difference / nutrients.calories * 100 else null
    val calorieIssue = when {
        difference > nutrients.calories * .10 + 1e-9 -> NutritionIssue.LARGE_MISMATCH
        difference > nutrients.calories * .05 + 1e-9 -> NutritionIssue.MISMATCH
        else -> null
    }
    // Допускаем округление трёх значений на этикетке. Для мл масса зависит от плотности.
    val issue = if (unit == "GRAM" && mass > 102.0 + 1e-9) NutritionIssue.EXCESS_MASS else calorieIssue
}

fun Product.nutritionCheck() = NutritionCheck(Nutrients(caloriesPer100, proteinPer100, fatPer100, carbsPer100), unit)

fun Food.portionCheck(): NutritionCheck? {
    if (dishId != null) return null
    val item = previousPortion ?: return ingredients.singleOrNull()?.product?.nutritionCheck()
    if (item.weight <= 0) return null
    val factor = 100.0 / item.weight
    return NutritionCheck(Nutrients(item.calories * factor, item.protein * factor, item.fat * factor, item.carbs * factor),
        if (item.milliliters) "ML" else "GRAM")
}
