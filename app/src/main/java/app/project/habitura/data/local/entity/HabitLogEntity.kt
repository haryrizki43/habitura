package app.project.habitura.data.local.entity

import androidx.room.*
import app.project.habitura.domain.model.HabitLog
import java.time.LocalDate

@Entity(
    tableName = "habit_logs",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["habitId", "localDate"], unique = true)],
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val localDate: String,
    val status: String = "DONE",
    val completedAt: Long?,
    val note: String? = null,
)

fun HabitLogEntity.toModel() = HabitLog(habitId, LocalDate.parse(localDate), completedAt, note)
fun HabitLog.toEntity() = HabitLogEntity(habitId = habitId, localDate = date.toString(), completedAt = completedAt, note = note)
