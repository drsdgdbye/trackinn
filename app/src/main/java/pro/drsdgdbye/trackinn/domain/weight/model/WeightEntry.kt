package pro.drsdgdbye.trackinn.domain.weight.model

data class WeightEntry(
    val id: Long = 0,
    val weightKg: Double,
    val recordedAt: Long = System.currentTimeMillis()
)
