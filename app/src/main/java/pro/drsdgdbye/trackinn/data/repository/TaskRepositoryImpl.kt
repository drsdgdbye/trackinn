package pro.drsdgdbye.trackinn.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pro.drsdgdbye.trackinn.data.db.dao.TaskDao
import pro.drsdgdbye.trackinn.data.db.entity.TaskEntity
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.data.mapper.toEntity
import pro.drsdgdbye.trackinn.domain.todo.model.*
import pro.drsdgdbye.trackinn.domain.todo.repository.TaskRepository

class TaskRepositoryImpl(private val taskDao: TaskDao) : TaskRepository {

    override fun getAll(): Flow<List<Task>> =
        taskDao.getAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(title: String, dueDate: Long?, dueTime: Long?): Long {
        val position = taskDao.getNextPosition()
        return taskDao.insert(
            TaskEntity(
                title = title,
                dueDate = dueDate,
                dueTime = dueTime,
                position = position
            )
        )
    }

    override suspend fun update(task: Task) = taskDao.update(task.toEntity().copy(updatedAt = System.currentTimeMillis()))

    override suspend fun delete(task: Task) = taskDao.delete(task.toEntity())

    override suspend fun deleteCompleted() = taskDao.deleteCompleted()

    override suspend fun updatePositions(tasks: List<Task>) {
        tasks.forEachIndexed { index, task ->
            taskDao.update(task.toEntity().copy(position = index))
        }
    }
}
