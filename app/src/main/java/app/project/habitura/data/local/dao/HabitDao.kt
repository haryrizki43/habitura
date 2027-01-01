package app.project.habitura.data.local.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import app.project.habitura.data.local.entity.HabitEntity

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt") fun observeAll(): Flow<List<HabitEntity>>
    @Query("SELECT * FROM habits ORDER BY createdAt") suspend fun all(): List<HabitEntity>
    @Query("SELECT * FROM habits WHERE id = :id") suspend fun get(id: Long): HabitEntity?
    @Insert suspend fun insert(habit: HabitEntity): Long
    // Jangan pakai REPLACE: itu menghapus baris lama dan ikut menghapus log (CASCADE).
    @Update suspend fun update(habit: HabitEntity)
    @Query("UPDATE habits SET isActive = :active, updatedAt = :now WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean, now: Long)
    @Query("UPDATE habits SET isActive = :active, updatedAt = :now WHERE id IN (:ids)")
    suspend fun setActiveBatch(ids: List<Long>, active: Boolean, now: Long)
    @Query("DELETE FROM habits WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM habits WHERE id IN (:ids)") suspend fun deleteBatch(ids: List<Long>)
    @Query("DELETE FROM habits") suspend fun clear()
}
