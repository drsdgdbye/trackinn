package pro.drsdgdbye.trackinn.domain.meditation.usecase

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.meditation.model.*
import pro.drsdgdbye.trackinn.domain.meditation.repository.SavedTimerRepository

class ObserveTimersUseCase(private val repository: SavedTimerRepository) {
    operator fun invoke(): Flow<List<SavedTimer>> =
        repository.getAllTimers()
}

class GetTimerUseCase(private val repository: SavedTimerRepository) {
    suspend operator fun invoke(id: Long): SavedTimer? =
        repository.getTimerById(id)
}

class CreateTimerUseCase(private val repository: SavedTimerRepository) {
    suspend operator fun invoke(timer: SavedTimer): Long =
        repository.createTimer(timer)
}

class UpdateTimerUseCase(private val repository: SavedTimerRepository) {
    suspend operator fun invoke(timer: SavedTimer) =
        repository.updateTimer(timer)
}

class DeleteTimerUseCase(private val repository: SavedTimerRepository) {
    suspend operator fun invoke(timer: SavedTimer) =
        repository.deleteTimer(timer)
}

class ObserveSessionsUseCase(private val repository: SavedTimerRepository) {
    operator fun invoke(): Flow<List<MeditationSession>> =
        repository.getAllSessions()
}

class RecordSessionUseCase(private val repository: SavedTimerRepository) {
    suspend operator fun invoke(timer: SavedTimer, startedAt: Long, remainingSeconds: Int, completed: Boolean): Long =
        repository.createSession(
            MeditationSession(
                startedAt = startedAt,
                durationMinutes = (timer.totalSeconds - remainingSeconds) / 60,
                completedAt = if (completed) System.currentTimeMillis() else null,
                wasCompleted = completed
            )
        )
}

class ReorderTimersUseCase(private val repository: SavedTimerRepository) {
    suspend operator fun invoke(timers: List<SavedTimer>) =
        repository.updatePositions(timers)
}
