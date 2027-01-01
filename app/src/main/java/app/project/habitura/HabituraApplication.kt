package app.project.habitura

import android.app.Application
import androidx.room.Room
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import app.project.habitura.data.local.HabituraDatabase
import app.project.habitura.data.preferences.SettingsDataStore
import app.project.habitura.data.repository.*
import app.project.habitura.domain.repository.HabitRepository
import app.project.habitura.notification.HabitForegroundService
import app.project.habitura.notification.NotificationHelper
import app.project.habitura.domain.usecase.HabitRules
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import app.project.habitura.data.backup.BackupScheduler

class HabituraApplication : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val repository: HabitRepository by lazy {
        HabitRepositoryImpl(
            Room.databaseBuilder(this, HabituraDatabase::class.java, "habitura.db")
                .addMigrations(HabituraDatabase.MIGRATION_1_2, HabituraDatabase.MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
        )
    }
    val settings by lazy { SettingsDataStore(this) }
    val backup by lazy { BackupManager(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        scope.launch {
            rescheduleAll()
            val backupSettings = settings.settings.first()
            if (backupSettings.backupMode == "AUTO") {
                BackupScheduler.schedule(this@HabituraApplication)
            }
        }
    }

    suspend fun rescheduleAll() {
        val appSettings = settings.settings.first()
        val enabled = appSettings.notifications
        val data = repository.all()
        val today = LocalDate.now()
        data.habits.forEach {
            if (!enabled) NotificationHelper.cancelAlarmSession(this, it.id)
            NotificationHelper.schedule(this, it, enabled)
            val missedDueAt = NotificationHelper.missedReminderDueAt(this, it.id)
            if (missedDueAt != null) {
                val missedDate = Instant.ofEpochMilli(missedDueAt)
                    .atZone(ZoneId.systemDefault()).toLocalDate()
                val stillEligible = enabled && !it.useAlarm && it.isActive &&
                    it.reminderEnabled && missedDate == today && today >= it.startDate &&
                    HabitRules.isScheduled(it, today, data.datesOf(it.id))
                if (stillEligible) {
                    NotificationHelper.rescheduleMissedReminder(this, it.id, missedDueAt)
                } else {
                    NotificationHelper.clearMissedReminder(this, it.id)
                    if (!it.useAlarm) NotificationHelper.cancelPhase(this, it.id)
                }
            }
            if (enabled && it.isActive && it.reminderEnabled && it.useAlarm &&
                NotificationHelper.isIgnoredReminder(this, it.id) &&
                today >= it.startDate && HabitRules.isScheduled(it, today, data.datesOf(it.id))
            ) {
                val dueAt = today.atTime(it.reminderHour, it.reminderMinute)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                if (dueAt <= System.currentTimeMillis()) {
                    NotificationHelper.scheduleIgnoredReminder(this, it.id, dueAt)
                }
            }
        }
        if (enabled) {
            HabitForegroundService.start(this)
        } else {
            HabitForegroundService.stop(this)
        }
        NotificationHelper.scheduleMotivation(this, enabled)
    }
}
