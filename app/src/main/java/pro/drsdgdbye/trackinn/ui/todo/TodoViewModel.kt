package pro.drsdgdbye.trackinn.ui.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.todo.model.Task
import pro.drsdgdbye.trackinn.domain.todo.usecase.ClearCompletedTasksUseCase
import pro.drsdgdbye.trackinn.domain.todo.usecase.CreateTaskUseCase
import pro.drsdgdbye.trackinn.domain.todo.usecase.DeleteTaskUseCase
import pro.drsdgdbye.trackinn.domain.todo.usecase.ObserveTasksUseCase
import pro.drsdgdbye.trackinn.domain.todo.usecase.ReorderTasksUseCase
import pro.drsdgdbye.trackinn.domain.todo.usecase.ToggleTaskUseCase
import pro.drsdgdbye.trackinn.domain.todo.usecase.UpdateTaskUseCase

class TodoViewModel(
    observeTasks: ObserveTasksUseCase,
    private val createTaskUseCase: CreateTaskUseCase,
    private val updateTaskUseCase: UpdateTaskUseCase,
    private val toggleTask: ToggleTaskUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val clearCompletedTasks: ClearCompletedTasksUseCase,
    private val reorderTasks: ReorderTasksUseCase,
) : ViewModel() {

    val tasks: MutableStateFlow<List<Task>> = MutableStateFlow(emptyList())

    init {
        viewModelScope.launch {
            observeTasks().collect { tasks.value = it }
        }
    }

    fun toggleDone(task: Task) {
        viewModelScope.launch { toggleTask(task) }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch { deleteTaskUseCase(task) }
    }

    fun deleteCompleted() {
        viewModelScope.launch { clearCompletedTasks() }
    }

    fun createTask(title: String, dueDate: Long?, dueTime: Long?, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val saved = try {
                createTaskUseCase(title, dueDate, dueTime)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            onComplete(saved)
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch { updateTaskUseCase(task) }
    }

    fun updatePositions(taskList: List<Task>) {
        viewModelScope.launch { reorderTasks(taskList) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                TodoViewModel(
                    container.observeTasks,
                    container.createTask,
                    container.updateTask,
                    container.toggleTask,
                    container.deleteTask,
                    container.clearCompletedTasks,
                    container.reorderTasks,
                )
            }
        }
    }
}
