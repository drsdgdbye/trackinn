package pro.drsdgdbye.trackinn.domain.calorie.model

data class MealItem(
    val id: Long = 0,
    val mealId: Long,
    val productId: Long? = null,
    val compositeDishId: Long? = null,
    val name: String,
    val weight: Double,
    val calories: Double,
    val proteinPer100: Double = 0.0,
    val fatPer100: Double = 0.0,
    val carbsPer100: Double = 0.0,
    val protein: Double = 0.0,
    val fat: Double = 0.0,
    val carbs: Double = 0.0,
    val milliliters: Boolean = false,
    val pieceSize: Double? = null,
    val pieceCount: Double? = null
) {
    val portion get() = Portion(weight, pieceSize, pieceCount)
    fun resized(newWeight: Double, count: Double? = null): MealItem {
        require(Portion(newWeight, pieceSize, count).valid)
        if (newWeight == weight) return copy(pieceCount = count)
        return copy(
            pieceCount = count,
            weight = newWeight,
            calories = if (weight > 0) calories * newWeight / weight else calories,
            protein = proteinPer100 * newWeight / 100,
            fat = fatPer100 * newWeight / 100,
            carbs = carbsPer100 * newWeight / 100
        )
    }
}
