package pro.drsdgdbye.trackinn.domain.calorie.model

data class CompositeDish(
    val id: Long = 0,
    val name: String,
    val dishType: String,
    val cookedWeightGrams: Double
)
