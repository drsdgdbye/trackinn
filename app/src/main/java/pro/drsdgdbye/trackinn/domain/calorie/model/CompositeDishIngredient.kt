package pro.drsdgdbye.trackinn.domain.calorie.model

data class CompositeDishIngredient(
    val id: Long = 0,
    val dishId: Long,
    val productId: Long?,
    val quantity: Double,
    val position: Int,
    val pieceSize: Double? = null,
    val pieceCount: Double? = null
)
