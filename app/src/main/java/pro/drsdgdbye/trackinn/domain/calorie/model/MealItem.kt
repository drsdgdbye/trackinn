package pro.drsdgdbye.trackinn.domain.calorie.model

data class MealItem(
    val id: Long = 0,
    val mealId: Long,
    val productId: Long? = null,
    val compositeDishId: Long? = null,
    val name: String,
    val weight: Int,
    val calories: Int,
    val proteinPer100: Int = 0,
    val fatPer100: Int = 0,
    val carbsPer100: Int = 0,
    val protein: Int = 0,
    val fat: Int = 0,
    val carbs: Int = 0,
    val milliliters: Boolean = false
)
