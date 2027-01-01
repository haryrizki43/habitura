package app.project.habitura

import app.project.habitura.domain.model.*
import app.project.habitura.domain.usecase.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.DayOfWeek.*
import java.time.LocalDate

class HabitRulesTest {
    private val mon = LocalDate.of(2026, 12, 7) // Senin
    private val mwf = Habit(id = 1, title = "A", days = setOf(MONDAY, WEDNESDAY, FRIDAY), startDate = mon)
    private val weekly = Habit(id = 2, title = "B", frequency = Frequency.WEEKLY, weeklyTarget = 2, startDate = mon)
    private fun d(n: Long) = mon.plusDays(n)

    @Test fun tuesdayIsNotAFailure() {
        assertFalse(HabitRules.isScheduled(mwf, d(1), emptySet()))
        assertEquals(Streak(3, 3), HabitRules.streak(mwf, setOf(d(0), d(2), d(4)), d(6)))
    }

    @Test fun todayNotDoneKeepsStreak() =
        assertEquals(Streak(2, 2), HabitRules.streak(mwf, setOf(d(0), d(2)), d(4)))

    @Test fun missedDayResetsCurrent() =
        assertEquals(Streak(1, 2), HabitRules.streak(mwf, setOf(d(0), d(2), d(7)), d(8)))

    @Test fun weeklyStreakIgnoresRunningWeek() =
        assertEquals(Streak(1, 1), HabitRules.streak(weekly, setOf(d(1), d(3), d(8)), d(9)))

    @Test fun weeklyTargetReachedIsNoLongerScheduled() =
        assertFalse(HabitRules.isScheduled(weekly, d(4), setOf(d(0), d(1))))

    @Test fun completionRate() {
        val data = HabitData(listOf(mwf, weekly), listOf(HabitLog(1, d(0)), HabitLog(2, d(1)), HabitLog(2, d(2)), HabitLog(2, d(3))))
        assertEquals(Progress(3, 5), HabitRules.period(data, d(0), d(6)))
        assertEquals(60, HabitRules.period(data, d(0), d(6)).percent)
    }

    @Test fun archivedHabitKeepsHistory() {
        val data = HabitData(listOf(mwf.copy(isActive = false, endDate = d(3))), listOf(HabitLog(1, d(0))))
        assertEquals(Progress(1, 2), HabitRules.period(data, d(0), d(6)))
    }
}
