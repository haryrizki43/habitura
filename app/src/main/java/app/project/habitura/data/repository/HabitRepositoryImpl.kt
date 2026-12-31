package app.project.habitura.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.combine
import app.project.habitura.data.local.HabituraDatabase
import app.project.habitura.data.local.entity.*
import app.project.habitura.domain.model.*
import app.project.habitura.domain.repository.HabitRepository
import java.time.LocalDate

class HabitRepositoryImpl(private val db: HabituraDatabase) : HabitRepository {
    private val habits = db.habits()
    private val logs = db.logs()

    override val data = combine(habits.observeAll(), logs.observeAll()) { h, l ->
        HabitData(h.map { it.toModel() }, l.map { it.toModel() })
    }

    override suspend fun get(id: Long) = habits.get(id)?.toModel()
    override suspend fun all() = db.withTransaction {
        HabitData(habits.all().map { it.toModel() }, logs.all().map { it.toModel() })
    }

    override suspend fun save(habit: Habit): Long {
        val now = System.currentTimeMillis()
        return if (habit.id == 0L) {
            habits.insert(habit.copy(createdAt = now, updatedAt = now).toEntity())
        } else {
            habits.update(habit.copy(updatedAt = now).toEntity())
            habit.id
        }
    }

    override suspend fun archive(id: Long, archived: Boolean) =
        habits.setActive(id, !archived, System.currentTimeMillis())

    override suspend fun archiveBatch(ids: List<Long>, archived: Boolean) {
        if (ids.isNotEmpty()) habits.setActiveBatch(ids, !archived, System.currentTimeMillis())
    }

    override suspend fun delete(id: Long) = habits.delete(id)

    override suspend fun deleteBatch(ids: List<Long>) {
        if (ids.isNotEmpty()) habits.deleteBatch(ids)
    }

    override suspend fun setDone(habitId: Long, date: LocalDate, done: Boolean) {
        if (done) logs.insert(HabitLog(habitId, date, System.currentTimeMillis()).toEntity())
        else logs.delete(habitId, date.toString())
    }

    override suspend fun replaceAll(data: HabitData) = db.withTransaction {
        habits.clear() // log ikut terhapus lewat CASCADE
        data.habits.forEach { habits.insert(it.toEntity()) }
        data.logs.forEach { logs.insert(it.toEntity()) }
    }
}
