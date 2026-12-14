package pro.drsdgdbye.trackinn.domain.todo.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.todo.model.*

interface TaskRepository {
    fun getAll(): Flow<List<Task>>
    suspend fun create(title: String, dueDate: Long?, dueTime: Long?): Long
    suspend fun update(task: Task)
    suspend fun delete(task: Task)
    suspend fun deleteCompleted()
    suspend fun updatePositions(tasks: List<Task>)
}
