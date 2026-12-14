package pro.drsdgdbye.trackinn.domain.calorie.model

data class CompositeDishIngredient(
    val id: Long = 0,
    val dishId: Long,
    val productId: Long?,
    val quantity: Int,
    val position: Int
)
