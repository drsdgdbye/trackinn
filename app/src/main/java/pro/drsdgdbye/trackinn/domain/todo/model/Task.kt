package pro.drsdgdbye.trackinn.domain.todo.model

import java.util.Calendar
data class Task(
    val id: Long = 0,
    val title: String,
    val isDone: Boolean = false,
    val dueDate: Long? = null,
    val dueTime: Long? = null,
    val position: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

fun deadlineUrgency(dueDate: Long?, dueTime: Long?, now: Long): Float {
    if (dueDate == null) return 0f
    val time = dueTime?.let { Calendar.getInstance().apply { timeInMillis = it } }
    val deadline = Calendar.getInstance().apply {
        timeInMillis = dueDate
        set(Calendar.HOUR_OF_DAY, time?.get(Calendar.HOUR_OF_DAY) ?: 23)
        set(Calendar.MINUTE, time?.get(Calendar.MINUTE) ?: 59)
        set(Calendar.SECOND, if (time == null) 59 else 0)
        set(Calendar.MILLISECOND, 0)
    }
    val hours = (deadline.timeInMillis - now) / 3_600_000L
    return (24 - hours.coerceIn(0, 24)) / 24f
}
