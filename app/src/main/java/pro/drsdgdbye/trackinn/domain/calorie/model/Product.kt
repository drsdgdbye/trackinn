package pro.drsdgdbye.trackinn.domain.calorie.model

data class Product(
    val id: Long = 0,
    val name: String,
    val category: String? = null,
    val unit: String = "GRAM",
    val caloriesPer100: Double,
    val proteinPer100: Double,
    val fatPer100: Double,
    val carbsPer100: Double,
    val lastModified: Long = System.currentTimeMillis(),
    val barcode: String? = null,
    val pieceSize: Double? = null
)
