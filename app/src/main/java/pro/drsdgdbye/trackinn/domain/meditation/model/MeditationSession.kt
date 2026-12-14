package pro.drsdgdbye.trackinn.domain.meditation.model

data class MeditationSession(
    val id: Long = 0,
    val startedAt: Long,
    val durationMinutes: Int,
    val completedAt: Long? = null,
    val wasCompleted: Boolean = false
)
