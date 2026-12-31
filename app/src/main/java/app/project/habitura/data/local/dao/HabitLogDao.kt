package app.project.habitura.data.local.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import app.project.habitura.data.local.entity.HabitLogEntity

@Dao
interface HabitLogDao {
    @Query("SELECT * FROM habit_logs") fun observeAll(): Flow<List<HabitLogEntity>>
    @Query("SELECT * FROM habit_logs") suspend fun all(): List<HabitLogEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(log: HabitLogEntity)
    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND localDate = :date")
    suspend fun delete(habitId: Long, date: String)
}
