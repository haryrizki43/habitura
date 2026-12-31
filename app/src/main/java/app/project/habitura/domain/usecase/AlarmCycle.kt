package app.project.habitura.domain.usecase

object AlarmCycle {
    const val RING_DURATION_MS = 10 * 60 * 1000L
    const val SNOOZE_DURATION_MS = 10 * 60 * 1000L
    const val MAX_DURATION_MS = 30 * 60 * 1000L
    const val IGNORED_REMINDER_INTERVAL_MS = 30 * 60 * 1000L

    fun cutoffAt(dueAt: Long): Long = dueAt + MAX_DURATION_MS

    fun missedReminderAt(dueAt: Long): Long = dueAt + IGNORED_REMINDER_INTERVAL_MS

    fun ringUntil(now: Long, dueAt: Long): Long? =
        now.takeIf { it < cutoffAt(dueAt) }?.let {
            minOf(it + RING_DURATION_MS, cutoffAt(dueAt))
        }

    fun snoozeUntil(now: Long, dueAt: Long): Long? =
        now.takeIf { it < cutoffAt(dueAt) }?.let {
            minOf(it + SNOOZE_DURATION_MS, cutoffAt(dueAt))
        }
}
