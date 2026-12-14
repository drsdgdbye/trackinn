package pro.drsdgdbye.trackinn.domain.meditation.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.meditation.model.*

interface SavedTimerRepository {
    fun getAllTimers(): Flow<List<SavedTimer>>
    suspend fun getTimerById(id: Long): SavedTimer?
    suspend fun createTimer(timer: SavedTimer): Long
    suspend fun updateTimer(timer: SavedTimer)
    suspend fun deleteTimer(timer: SavedTimer)
    fun getAllSessions(): Flow<List<MeditationSession>>
    suspend fun createSession(session: MeditationSession): Long
    suspend fun deleteAllSessions()
    suspend fun updatePositions(timers: List<SavedTimer>)
}
