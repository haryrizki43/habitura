package app.project.habitura.domain.repository

import kotlinx.coroutines.flow.Flow
import app.project.habitura.domain.model.*
import java.time.LocalDate

interface HabitRepository {
    val data: Flow<HabitData>
    suspend fun get(id: Long): Habit?
    suspend fun all(): HabitData
    suspend fun save(habit: Habit): Long
    suspend fun archive(id: Long, archived: Boolean)
    suspend fun archiveBatch(ids: List<Long>, archived: Boolean)
    suspend fun delete(id: Long)
    suspend fun deleteBatch(ids: List<Long>)
    suspend fun setDone(habitId: Long, date: LocalDate, done: Boolean)
    suspend fun replaceAll(data: HabitData)
}
