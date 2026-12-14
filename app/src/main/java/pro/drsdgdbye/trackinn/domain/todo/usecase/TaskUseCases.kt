package pro.drsdgdbye.trackinn.domain.todo.usecase

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.todo.model.*
import pro.drsdgdbye.trackinn.domain.todo.repository.TaskRepository

class ObserveTasksUseCase(private val repository: TaskRepository) {
    operator fun invoke(): Flow<List<Task>> =
        repository.getAll()
}

class CreateTaskUseCase(private val repository: TaskRepository) {
    suspend operator fun invoke(title: String, dueDate: Long?, dueTime: Long?): Long =
        repository.create(title, dueDate, dueTime)
}

class UpdateTaskUseCase(private val repository: TaskRepository) {
    suspend operator fun invoke(task: Task) =
        repository.update(task)
}

class DeleteTaskUseCase(private val repository: TaskRepository) {
    suspend operator fun invoke(task: Task) =
        repository.delete(task)
}

class ClearCompletedTasksUseCase(private val repository: TaskRepository) {
    suspend operator fun invoke() =
        repository.deleteCompleted()
}

class ReorderTasksUseCase(private val repository: TaskRepository) {
    suspend operator fun invoke(tasks: List<Task>) =
        repository.updatePositions(tasks)
}

class ToggleTaskUseCase(private val repository: TaskRepository) {
    suspend operator fun invoke(task: Task) = repository.update(task.copy(isDone = !task.isDone))
}
