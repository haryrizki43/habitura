package app.project.habitura.notification

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.project.habitura.MainActivity
import app.project.habitura.R
import app.project.habitura.domain.model.Habit
import app.project.habitura.domain.usecase.AlarmCycle
import java.time.ZonedDateTime
import kotlin.random.Random

object NotificationHelper {
    private const val CHANNEL_NOTIF = "reminders"
    private const val CHANNEL_ALARM = "alarms"
    private const val PRE_REMINDER_MINUTES = 30L
    private const val MOTIVATION_REQUEST_CODE = 2_000_000
    private val motivationMessages = listOf(
        "Setiap langkah kecil hari ini membangun hasil yang besar besok.",
        "Konsistensi mengalahkan motivasi. Tetap lanjutkan progresmu!",
        "Kamu tidak harus sempurna, cukup terus maju sedikit demi sedikit.",
        "Habit kecil yang dilakukan rutin akan mengubah hidupmu.",
        "Bangga pada dirimu karena memilih untuk terus berprogres.",
        "Lakukan satu hal baik sekarang, masa depanmu akan berterima kasih.",
        "Disiplin hari ini adalah hadiah untuk diri sendiri di kemudian hari.",
        "Progres kecil tetaplah progres. Jangan berhenti sekarang.",
    )

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_NOTIF, "Habit reminders", NotificationManager.IMPORTANCE_DEFAULT)
        )

        val alarmChannel = NotificationChannel(CHANNEL_ALARM, "Habit Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()
            setSound(soundUri, audioAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 800, 400, 800)
        }
        manager.createNotificationChannel(alarmChannel)
    }

    fun canExact(context: Context) = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 23) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            return pm.isIgnoringBatteryOptimizations(context.packageName)
        }
        return true
    }

    fun requestIgnoreBatteryOptimization(context: Context) {
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    private fun alarm(context: Context, id: Long, dueAt: Long? = null) = PendingIntent.getBroadcast(
        context, id.toInt(),
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION)
            .putExtra("id", id).apply { if (dueAt != null) putExtra("dueAt", dueAt) }
            .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun cancel(context: Context, id: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION)
        val pendingIntent = PendingIntent.getBroadcast(
            context, id.toInt(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            context.getSystemService(AlarmManager::class.java).cancel(pendingIntent)
            pendingIntent.cancel()
        }
        cancelPreReminder(context, id)
    }

    fun cancelPreReminder(context: Context, id: Long) {
        val pendingIntent = PendingIntent.getBroadcast(
            context, preReminderRequestCode(id),
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_PRE_REMINDER),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun preReminderRequestCode(id: Long) =
        (id and 0x7FFFFFFF).toInt() xor 0x51A31

    fun cancelAlarmSession(context: Context, id: Long) {
        cancelPhase(context, id)
        HabitForegroundService.stopAlarm(context, id)
        NotificationManagerCompat.from(context).cancel(id.toInt())
        ignoredReminders(context).edit()
            .remove("habit_$id")
            .remove("missed_$id")
            .apply()
    }

    fun cancelIgnoredReminder(context: Context, id: Long) {
        cancelPhase(context, id)
        NotificationManagerCompat.from(context).cancel(ignoredReminderNotificationId(id))
        NotificationManagerCompat.from(context).cancel(id.toInt())
        ignoredReminders(context).edit()
            .remove("habit_$id")
            .remove("missed_$id")
            .apply()
    }

    fun scheduleIgnoredReminder(context: Context, id: Long, dueAt: Long) {
        ignoredReminders(context).edit().putLong("habit_$id", dueAt).apply()
        val nextAt = System.currentTimeMillis() + AlarmCycle.IGNORED_REMINDER_INTERVAL_MS
        schedulePhase(context, id, dueAt, nextAt, ReminderReceiver.PHASE_REPEAT)
    }

    fun isIgnoredReminder(context: Context, id: Long): Boolean =
        ignoredReminders(context).contains("habit_$id")

    fun scheduleMissedReminder(context: Context, id: Long, dueAt: Long) {
        ignoredReminders(context).edit().putLong("missed_$id", dueAt).apply()
        schedulePhase(
            context,
            id,
            dueAt,
            AlarmCycle.missedReminderAt(dueAt),
            ReminderReceiver.PHASE_MISSED
        )
    }

    fun missedReminderDueAt(context: Context, id: Long): Long? =
        ignoredReminders(context).takeIf { it.contains("missed_$id") }
            ?.getLong("missed_$id", 0L)

    fun rescheduleMissedReminder(context: Context, id: Long, dueAt: Long) {
        val at = maxOf(AlarmCycle.missedReminderAt(dueAt), System.currentTimeMillis())
        schedulePhase(context, id, dueAt, at, ReminderReceiver.PHASE_MISSED)
    }

    fun clearMissedReminder(context: Context, id: Long) {
        ignoredReminders(context).edit().remove("missed_$id").apply()
    }

    private fun ignoredReminders(context: Context) =
        context.getSharedPreferences("habitura_ignored_reminders", Context.MODE_PRIVATE)

    private fun ignoredReminderNotificationId(id: Long) =
        (id.toInt() xor 0x51A31)

    private fun NotificationCompat.Builder.setFullText(title: CharSequence, text: CharSequence) =
        setContentTitle(title)
            .setContentText(text)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(text)
            )

    fun schedulePhase(context: Context, id: Long, dueAt: Long, at: Long, phase: String) {
        val pendingIntent = PendingIntent.getBroadcast(
            context, id.toInt(),
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_PHASE)
                .putExtra("id", id).putExtra("dueAt", dueAt).putExtra("phase", phase),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = context.getSystemService(AlarmManager::class.java)
        if (canExact(context)) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
        }
    }

    fun cancelPhase(context: Context, id: Long) {
        val pendingIntent = PendingIntent.getBroadcast(
            context, id.toInt(),
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_PHASE),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /** Satu alarm per habit untuk waktu terdekat; dijadwalkan lagi setelah berbunyi. */
    fun schedule(context: Context, habit: Habit, enabled: Boolean) {
        cancel(context, habit.id)
        if (!enabled || !habit.isActive || !habit.reminderEnabled || habit.days.isEmpty()) return
        val now = ZonedDateTime.now()
        val next = (0L..7L).map {
            now.toLocalDate().plusDays(it).atTime(habit.reminderHour, habit.reminderMinute).atZone(now.zone)
        }.first { it.isAfter(now) && it.dayOfWeek in habit.days }
        val at = next.toInstant().toEpochMilli()
        val preAt = at - PRE_REMINDER_MINUTES * 60_000L
        val manager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = alarm(context, habit.id, at)
        val openIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        if (canExact(context)) {
            // Using setAlarmClock guarantees OEM battery killers (Xiaomi, Oppo, Vivo, Samsung)
            // deliver broadcast when the app is closed.
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, openIntent), pendingIntent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
        }
        if (preAt > System.currentTimeMillis()) {
            val preIntent = PendingIntent.getBroadcast(
                context,
                preReminderRequestCode(habit.id),
                Intent(context, ReminderReceiver::class.java)
                    .setAction(ReminderReceiver.ACTION_PRE_REMINDER)
                    .putExtra("id", habit.id)
                    .putExtra("dueAt", at),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (canExact(context)) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, preAt, preIntent)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, preAt, preIntent)
            }
        }
    }

    fun scheduleMotivation(context: Context, enabled: Boolean) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context,
            MOTIVATION_REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_MOTIVATION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.cancel(intent)
        if (!enabled) {
            intent.cancel()
            return
        }

        val now = ZonedDateTime.now()
        val startHour = 8
        val endHour = 21
        var at = now.plusMinutes(Random.nextLong(90, 241).toLong())
        val atHour = at.hour
        if (atHour < startHour || atHour >= endHour) {
            at = now.toLocalDate().plusDays(if (now.hour >= endHour || atHour >= endHour) 1 else 0)
                .atTime(startHour, Random.nextInt(0, 60)).atZone(now.zone)
        }
        val atMillis = at.toInstant().toEpochMilli()
        if (canExact(context)) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
        }
    }

    fun show(context: Context, habit: Habit) {
        if (habit.useAlarm) {
            showAlarm(context, habit, snoozing = false, dueAt = System.currentTimeMillis())
            return
        }
        if (!hasNotificationPermission(context)) return
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(context, CHANNEL_NOTIF)
            .setSmallIcon(R.drawable.ic_sprout)
            .setFullText(habit.title, "Saatnya melakukan habit kamu!")
            .setContentIntent(open)
            .setAutoCancel(true)
        NotificationManagerCompat.from(context).notify(habit.id.toInt(), builder.build())
    }

    fun showPreReminder(context: Context, habit: Habit) {
        if (!hasNotificationPermission(context)) return
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_NOTIF)
            .setSmallIcon(R.drawable.ic_sprout)
            .setFullText(
                "${habit.title} dimulai dalam 30 menit",
                "Siapkan dirimu dan selesaikan satu langkah untuk jadi lebih baik."
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify((habit.id.toInt() xor 0x51A31), notification)
    }

    fun showIgnoredReminder(context: Context, habit: Habit) {
        if (!hasNotificationPermission(context)) return
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_NOTIF)
            .setSmallIcon(R.drawable.ic_sprout)
            .setFullText(habit.title, "Habit belum diselesaikan. Ingat untuk melakukannya sekarang.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(ignoredReminderNotificationId(habit.id), notification)
    }

    fun showMotivation(context: Context) {
        if (!hasNotificationPermission(context)) return
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_NOTIF)
            .setSmallIcon(R.drawable.ic_sprout)
            .setFullText("Tetap konsisten!", motivationMessages.random())
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(MOTIVATION_REQUEST_CODE, notification)
    }

    fun showAlarm(context: Context, habit: Habit, snoozing: Boolean, dueAt: Long) {
        if (!hasNotificationPermission(context)) return
        val soundUri = alarmSound(habit)
        val vibePattern = if (habit.vibrateEnabled) longArrayOf(0, 800, 400, 800) else longArrayOf(0)
        val channelId = "alarm_channel_v2_${(soundUri.toString() + habit.vibrateEnabled).hashCode()}"
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(channelId) == null) {
            val channel = NotificationChannel(channelId, "Habit Alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(habit.vibrateEnabled)
                if (habit.vibrateEnabled) vibrationPattern = vibePattern
            }
            manager.createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = habit.title
        val text = if (snoozing) "Alarm ditunda selama 10 menit." else "Saatnya melakukan habit kamu!"
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_sprout)
            .setFullText(title, text)
            .setContentIntent(open)
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(null)
            .setVibrate(if (habit.vibrateEnabled) vibePattern else longArrayOf(0))
            .addAction(0, "Snooze 10 menit", alarmAction(context, habit.id, ReminderReceiver.ACTION_SNOOZE, dueAt))
            .addAction(0, "Matikan", alarmAction(context, habit.id, ReminderReceiver.ACTION_STOP, dueAt))
        NotificationManagerCompat.from(context).notify(habit.id.toInt(), builder.build())
    }

    fun showMissed(context: Context, habit: Habit) {
        if (!hasNotificationPermission(context)) return
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_NOTIF)
            .setSmallIcon(R.drawable.ic_sprout)
            .setFullText("Habit tertinggal", "Ada habit yang tertinggal: ${habit.title}")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(habit.id.toInt(), notification)
    }

    private fun hasNotificationPermission(context: Context) =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

    private fun alarmSound(habit: Habit) =
        if (habit.alarmSoundUri.isNotBlank()) Uri.parse(habit.alarmSoundUri)
        else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

    private fun alarmAction(context: Context, id: Long, action: String, dueAt: Long? = null) = PendingIntent.getBroadcast(
        context, id.toInt(), Intent(context, ReminderReceiver::class.java)
            .setAction(action).putExtra("id", id).apply { if (dueAt != null) putExtra("dueAt", dueAt) },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
