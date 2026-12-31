package app.project.habitura.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

enum class Frequency { DAILY, WEEKLY }

/**
 * DAILY : dijadwalkan pada [days].
 * WEEKLY: cukup [weeklyTarget] kali per minggu (hari bebas); [days] hanya untuk pengingat.
 */
data class Habit(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Umum",
    val icon: String = "star",
    val color: String = "#0E7490",
    val frequency: Frequency = Frequency.DAILY,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val weeklyTarget: Int = 3,
    val targetValue: Int? = null,
    val targetUnit: String = "",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val useAlarm: Boolean = false,
    val vibrateEnabled: Boolean = true,
    val alarmSoundUri: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val startDate: LocalDate = LocalDate.now(),
    /** Tanggal diarsipkan; null bila masih aktif. */
    val endDate: LocalDate? = null,
)

data class HabitLog(val habitId: Long, val date: LocalDate, val completedAt: Long? = null, val note: String? = null)

data class HabitData(val habits: List<Habit> = emptyList(), val logs: List<HabitLog> = emptyList()) {
    /** habitId -> tanggal-tanggal selesai */
    val done: Map<Long, Set<LocalDate>> =
        logs.groupBy { it.habitId }.mapValues { e -> e.value.map { it.date }.toSet() }
    fun datesOf(id: Long): Set<LocalDate> = done[id].orEmpty()
}
