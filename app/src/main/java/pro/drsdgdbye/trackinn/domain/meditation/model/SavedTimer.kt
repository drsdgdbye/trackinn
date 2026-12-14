package pro.drsdgdbye.trackinn.domain.meditation.model

data class SavedTimer(
    val id: Long = 0,
    val name: String,
    val totalMinutes: Int,
    val prepSeconds: Int = 0,
    val checkpointMinutes: String = "",
    val startSound: String? = null,
    val endSound: String? = null,
    val checkpointSound: String? = null,
    val timerProgressColor: String = "#4CAF50",
    val checkpointPassedColor: String = "#4CAF50",
    val checkpointPendingColor: String = "#9E9E9E",
    val position: Int
) {
    val totalSeconds: Int get() = totalMinutes * 60
    val checkpoints: List<Int> = checkpointMinutes.split(',').mapNotNull { it.trim().toIntOrNull() }.sorted()
}
