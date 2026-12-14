package pro.drsdgdbye.trackinn.domain.calorie.model

data class Nutrients(val calories: Int, val protein: Int, val fat: Int, val carbs: Int)

object NutrientCalculation {

    data class IngredientNutrients(
        val quantity: Int,
        val caloriesPer100: Int,
        val proteinPer100: Int,
        val fatPer100: Int,
        val carbsPer100: Int
    )

    fun totals(ingredients: List<IngredientNutrients>) = calculate(ingredients, 100)

    fun per100(ingredients: List<IngredientNutrients>, cookedWeightGrams: Int) =
        calculate(ingredients, cookedWeightGrams)

    private fun calculate(ingredients: List<IngredientNutrients>, divisor: Int): Nutrients {
        if (divisor <= 0) return Nutrients(0, 0, 0, 0)
        var (c, p, f, cb) = listOf(0L, 0L, 0L, 0L)
        for (i in ingredients) {
            c += i.quantity.toLong() * i.caloriesPer100
            p += i.quantity.toLong() * i.proteinPer100
            f += i.quantity.toLong() * i.fatPer100
            cb += i.quantity.toLong() * i.carbsPer100
        }
        return Nutrients(
            (c / divisor.toDouble()).toInt(),
            (p / divisor.toDouble()).toInt(),
            (f / divisor.toDouble()).toInt(),
            (cb / divisor.toDouble()).toInt()
        )
    }
}
