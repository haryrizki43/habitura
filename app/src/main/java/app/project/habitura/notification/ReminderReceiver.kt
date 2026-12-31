package app.project.habitura.notification

import android.content.*
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import app.project.habitura.HabituraApplication
import app.project.habitura.domain.model.Habit
import app.project.habitura.domain.model.HabitData
import app.project.habitura.domain.usecase.AlarmCycle
import app.project.habitura.domain.usecase.HabitRules
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Menangani alarm, boot, perubahan jam/zona waktu, dan pembaruan aplikasi. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as HabituraApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                val settings = app.settings.settings.first()
                val enabled = settings.notifications
                when (intent.action) {
                    ACTION -> {
                        val id = intent.getLongExtra("id", 0)
                        val data = app.repository.all()
                        val habit = data.habits.find { it.id == id }
                        if (habit != null) {
                            val dueAt = intent.getLongExtra("dueAt", System.currentTimeMillis())
                            if (enabled && isEligible(habit, data, dueAt)) {
                                if (habit.useAlarm) beginRinging(context, habit, dueAt)
                                else {
                                    NotificationHelper.show(context, habit)
                                    NotificationHelper.scheduleMissedReminder(context, id, dueAt)
                                }
                            }
                            NotificationHelper.schedule(context, habit, enabled)
                        } else {
                            NotificationHelper.cancel(context, id)
                            NotificationHelper.cancelAlarmSession(context, id)
                        }
                    }
                    ACTION_PRE_REMINDER -> {
                        val id = intent.getLongExtra("id", 0)
                        val dueAt = intent.getLongExtra("dueAt", System.currentTimeMillis())
                        val data = app.repository.all()
                        val habit = data.habits.find { it.id == id }
                        if (enabled && habit != null && habit.isActive && habit.reminderEnabled &&
                            isEligible(habit, data, dueAt)
                        ) {
                            NotificationHelper.showPreReminder(context, habit)
                        }
                    }
                    ACTION_MOTIVATION -> {
                        if (enabled) {
                            NotificationHelper.showMotivation(context)
                        }
                        NotificationHelper.scheduleMotivation(context, enabled)
                    }
                    ACTION_PHASE, ACTION_SNOOZE, ACTION_STOP -> {
                        val id = intent.getLongExtra("id", 0)
                        val data = app.repository.all()
                        val habit = data.habits.find { it.id == id }
                        if (habit != null) {
                            when (intent.action) {
                                ACTION_PHASE -> handlePhase(context, habit, data, enabled, intent)
                                ACTION_SNOOZE -> {
                                    val dueAt = intent.getLongExtra("dueAt", System.currentTimeMillis())
                                    if (enabled && isEligible(habit, data, dueAt)) snooze(context, habit, dueAt)
                                    else NotificationHelper.cancelAlarmSession(context, id)
                                }
                                ACTION_STOP -> {
                                    val dueAt = intent.getLongExtra("dueAt", System.currentTimeMillis())
                                    NotificationHelper.cancelPhase(context, id)
                                    HabitForegroundService.stopAlarm(context, id)
                                    NotificationManagerCompat.from(context).cancel(id.toInt())
                                    if (enabled && isEligible(habit, data, dueAt)) {
                                        NotificationHelper.scheduleIgnoredReminder(context, id, dueAt)
                                    }
                                }
                            }
                        } else NotificationHelper.cancelAlarmSession(context, id)
                    }
                    else -> app.rescheduleAll()
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun handlePhase(context: Context, habit: Habit, data: HabitData, enabled: Boolean, intent: Intent) {
        val dueAt = intent.getLongExtra("dueAt", System.currentTimeMillis())
        if (!enabled || !isEligible(habit, data, dueAt)) {
            NotificationHelper.cancelAlarmSession(context, habit.id)
            return
        }
        when (intent.getStringExtra("phase")) {
            PHASE_MISSED -> {
                NotificationHelper.showMissed(context, habit)
                NotificationHelper.clearMissedReminder(context, habit.id)
            }
            PHASE_REPEAT -> {
                if (!enabled || !isEligible(habit, data, dueAt)) {
                    NotificationHelper.cancelIgnoredReminder(context, habit.id)
                    return
                }
                NotificationHelper.showIgnoredReminder(context, habit)
                NotificationHelper.scheduleIgnoredReminder(context, habit.id, dueAt)
            }
            PHASE_END_RING -> {
                HabitForegroundService.stopAlarm(context, habit.id)
                val nextRingAt = AlarmCycle.snoozeUntil(System.currentTimeMillis(), dueAt)
                if (nextRingAt == null) markMissed(context, habit)
                else {
                    NotificationHelper.showAlarm(context, habit, snoozing = true, dueAt = dueAt)
                    NotificationHelper.schedulePhase(context, habit.id, dueAt, nextRingAt, PHASE_RING)
                }
            }
            PHASE_RING -> beginRinging(context, habit, dueAt)
        }
    }

    private fun beginRinging(context: Context, habit: Habit, dueAt: Long) {
        val now = System.currentTimeMillis()
        val ringUntil = AlarmCycle.ringUntil(now, dueAt)
        if (ringUntil == null) {
            markMissed(context, habit)
            return
        }
        HabitForegroundService.startAlarm(context, habit.id, habit.alarmSoundUri)
        NotificationHelper.showAlarm(context, habit, snoozing = false, dueAt = dueAt)
        NotificationHelper.schedulePhase(context, habit.id, dueAt, ringUntil, PHASE_END_RING)
    }

    private fun snooze(context: Context, habit: Habit, dueAt: Long) {
        val ringAgainAt = AlarmCycle.snoozeUntil(System.currentTimeMillis(), dueAt)
        if (ringAgainAt == null) {
            markMissed(context, habit)
            return
        }
        NotificationHelper.cancelPhase(context, habit.id)
        HabitForegroundService.stopAlarm(context, habit.id)
        NotificationHelper.showAlarm(context, habit, snoozing = true, dueAt = dueAt)
        NotificationHelper.schedulePhase(context, habit.id, dueAt, ringAgainAt, PHASE_RING)
    }

    private fun markMissed(context: Context, habit: Habit) {
        NotificationHelper.cancelPhase(context, habit.id)
        HabitForegroundService.stopAlarm(context, habit.id)
        NotificationHelper.showMissed(context, habit)
    }

    private fun isEligible(habit: Habit, data: HabitData, dueAt: Long): Boolean {
        val today = Instant.ofEpochMilli(dueAt).atZone(ZoneId.systemDefault()).toLocalDate()
        val done = data.datesOf(habit.id)
        return habit.isActive && today !in done && HabitRules.isScheduled(habit, today, done)
    }

    companion object {
        const val ACTION = "app.project.habitura.REMIND"
        const val ACTION_PHASE = "app.project.habitura.ALARM_PHASE"
        const val ACTION_SNOOZE = "app.project.habitura.ALARM_SNOOZE"
        const val ACTION_STOP = "app.project.habitura.ALARM_STOP"
        const val ACTION_PRE_REMINDER = "app.project.habitura.PRE_REMINDER"
        const val ACTION_MOTIVATION = "app.project.habitura.MOTIVATION"
        const val PHASE_REPEAT = "repeat"
        const val PHASE_MISSED = "missed"
        private const val PHASE_RING = "ring"
        private const val PHASE_END_RING = "end_ring"
    }
}
