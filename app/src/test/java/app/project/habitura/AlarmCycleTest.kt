package app.project.habitura

import app.project.habitura.domain.usecase.AlarmCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlarmCycleTest {
    private val dueAt = 1_000_000L

    @Test
    fun ringsTenMinutesThenSnoozesTenMinutesThenRingsUntilThirtyMinuteLimit() {
        assertEquals(dueAt + 10 * 60_000L, AlarmCycle.ringUntil(dueAt, dueAt))
        assertEquals(dueAt + 20 * 60_000L, AlarmCycle.snoozeUntil(dueAt + 10 * 60_000L, dueAt))
        assertEquals(dueAt + 30 * 60_000L, AlarmCycle.ringUntil(dueAt + 20 * 60_000L, dueAt))
    }

    @Test
    fun manualSnoozeCannotExtendAlarmPastThirtyMinutes() {
        assertEquals(dueAt + 30 * 60_000L, AlarmCycle.snoozeUntil(dueAt + 25 * 60_000L, dueAt))
        assertNull(AlarmCycle.snoozeUntil(dueAt + 30 * 60_000L, dueAt))
        assertNull(AlarmCycle.ringUntil(dueAt + 30 * 60_000L, dueAt))
    }

    @Test
    fun lateDeliveryOnlyRingsUntilTheThirtyMinuteCutoff() {
        assertEquals(dueAt + 30 * 60_000L, AlarmCycle.ringUntil(dueAt + 25 * 60_000L, dueAt))
    }

    @Test
    fun ignoredAlarmRepeatsEveryThirtyMinutes() {
        assertEquals(30 * 60_000L, AlarmCycle.IGNORED_REMINDER_INTERVAL_MS)
    }

    @Test
    fun missedHabitReminderIsScheduledThirtyMinutesAfterHabitTime() {
        assertEquals(
            dueAt + 30 * 60_000L,
            AlarmCycle.missedReminderAt(dueAt)
        )
    }
}
