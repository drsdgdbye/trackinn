package pro.drsdgdbye.trackinn.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pro.drsdgdbye.trackinn.data.db.dao.MeditationSessionDao
import pro.drsdgdbye.trackinn.data.db.dao.SavedTimerDao
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.data.mapper.toEntity
import pro.drsdgdbye.trackinn.domain.meditation.model.*
import pro.drsdgdbye.trackinn.domain.meditation.repository.SavedTimerRepository

class SavedTimerRepositoryImpl(
    private val savedTimerDao: SavedTimerDao,
    private val meditationSessionDao: MeditationSessionDao
) : SavedTimerRepository {
    private val soundMigrationMap = mapOf(
        "plink" to "meditation_start",
        "bell" to "meditation_end",
        "chime" to "meditation_checkpoint",
        "gong" to "meditation_checkpoint",
        "drop" to "meditation_checkpoint"
    )

    private suspend fun migrateTimerIfNeeded(timer: SavedTimer): SavedTimer {
        var updated = timer
        val newStartSound = soundMigrationMap[timer.startSound] ?: timer.startSound
        val newEndSound = soundMigrationMap[timer.endSound] ?: timer.endSound
        val newCheckpointSound = soundMigrationMap[timer.checkpointSound] ?: timer.checkpointSound
        if (newStartSound != timer.startSound || newEndSound != timer.endSound || newCheckpointSound != timer.checkpointSound) {
            updated = timer.copy(
                startSound = newStartSound,
                endSound = newEndSound,
                checkpointSound = newCheckpointSound
            )
            updateTimer(updated)
        }
        return updated
    }

    override fun getAllTimers(): Flow<List<SavedTimer>> = savedTimerDao.getAll().map { rows ->
        rows.map { migrateTimerIfNeeded(it.toDomain()) }
    }

    override suspend fun getTimerById(id: Long): SavedTimer? = savedTimerDao.getById(id)?.toDomain()

    override suspend fun createTimer(timer: SavedTimer): Long {
        val position = savedTimerDao.getNextPosition()
        return savedTimerDao.insert(timer.toEntity().copy(position = position))
    }

    override suspend fun updateTimer(timer: SavedTimer) = savedTimerDao.update(timer.toEntity())

    override suspend fun deleteTimer(timer: SavedTimer) = savedTimerDao.delete(timer.toEntity())

    override fun getAllSessions(): Flow<List<MeditationSession>> =
        meditationSessionDao.getAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun createSession(session: MeditationSession): Long = meditationSessionDao.insert(session.toEntity())

    override suspend fun deleteAllSessions() = meditationSessionDao.deleteAll()

    override suspend fun updatePositions(timers: List<SavedTimer>) {
        timers.forEachIndexed { index, timer ->
            savedTimerDao.updatePosition(timer.id, index)
        }
    }
}
