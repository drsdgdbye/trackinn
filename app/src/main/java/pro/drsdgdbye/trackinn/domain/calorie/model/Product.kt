package pro.drsdgdbye.trackinn.domain.calorie.model

data class Product(
    val id: Long = 0,
    val name: String,
    val category: String? = null,
    val unit: String = "GRAM",
    val caloriesPer100: Int,
    val proteinPer100: Int,
    val fatPer100: Int,
    val carbsPer100: Int,
    val lastModified: Long = System.currentTimeMillis()
)
