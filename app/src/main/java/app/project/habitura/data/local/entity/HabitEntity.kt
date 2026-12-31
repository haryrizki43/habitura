package app.project.habitura.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import app.project.habitura.domain.model.*
import java.time.*

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String?,
    val category: String,
    val icon: String,
    val color: String,
    val frequencyType: String,
    /** "1,3,5" (1 = Senin) */
    val scheduledDays: String,
    val weeklyTarget: Int,
    val targetValue: Int?,
    val targetUnit: String?,
    val reminderEnabled: Boolean,
    val reminderHour: Int?,
    val reminderMinute: Int?,
    val useAlarm: Boolean = false,
    val vibrateEnabled: Boolean = true,
    val alarmSoundUri: String = "",
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

private fun Long.toDate() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

fun HabitEntity.toModel() = Habit(
    id, title, description.orEmpty(), category, icon, color, Frequency.valueOf(frequencyType),
    scheduledDays.split(",").filter { it.isNotBlank() }.map { DayOfWeek.of(it.toInt()) }.toSet(),
    weeklyTarget, targetValue, targetUnit.orEmpty(), reminderEnabled, reminderHour ?: 20,
    reminderMinute ?: 0, useAlarm, vibrateEnabled, alarmSoundUri, isActive, createdAt, updatedAt, createdAt.toDate(),
    if (isActive) null else updatedAt.toDate(),
)

fun Habit.toEntity() = HabitEntity(
    id, title, description, category, icon, color, frequency.name,
    days.map { it.value }.sorted().joinToString(","), weeklyTarget, targetValue, targetUnit,
    reminderEnabled, reminderHour, reminderMinute, useAlarm, vibrateEnabled, alarmSoundUri, isActive, createdAt, updatedAt,
)
