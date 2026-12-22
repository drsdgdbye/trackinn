package pro.drsdgdbye.trackinn.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.data.db.entity.WeightEntryEntity

@Dao
interface WeightEntryDao {
    @Query("SELECT * FROM body_measurements ORDER BY recordedAt DESC, id DESC")
    fun getAll(): Flow<List<WeightEntryEntity>>

    @Insert
    suspend fun insert(entry: WeightEntryEntity): Long

    @Query("UPDATE body_measurements SET value = :value WHERE id = :id")
    suspend fun update(id: Long, value: Double): Int

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("SELECT COUNT(*) FROM body_measurements")
    suspend fun getCount(): Int

    @Query("DELETE FROM body_measurements")
    suspend fun deleteAll()
}
