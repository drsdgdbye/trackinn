package pro.drsdgdbye.trackinn.domain.weight.model

enum class MeasurementType { WEIGHT, WAIST }

data class WeightEntry(
    val id: Long = 0,
    val value: Double,
    val type: MeasurementType,
    val recordedAt: Long = System.currentTimeMillis()
)
