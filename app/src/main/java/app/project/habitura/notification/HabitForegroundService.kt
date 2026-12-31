package app.project.habitura.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import app.project.habitura.MainActivity
import app.project.habitura.R

class HabitForegroundService : Service() {
    private val alarmPlayers = mutableMapOf<Long, MediaPlayer>()

    companion object {
        const val NOTIFICATION_ID = 999
        const val CHANNEL_FG = "foreground_service"
        private const val ACTION_PLAY_ALARM = "app.project.habitura.PLAY_ALARM"
        private const val ACTION_STOP_ALARM = "app.project.habitura.STOP_ALARM"
        private const val EXTRA_HABIT_ID = "habitId"
        private const val EXTRA_SOUND_URI = "soundUri"

        fun start(context: Context) {
            val intent = Intent(context, HabitForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, HabitForegroundService::class.java)
            context.stopService(intent)
        }

        fun startAlarm(context: Context, id: Long, soundUri: String) {
            val intent = Intent(context, HabitForegroundService::class.java)
                .setAction(ACTION_PLAY_ALARM)
                .putExtra(EXTRA_HABIT_ID, id)
                .putExtra(EXTRA_SOUND_URI, soundUri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun stopAlarm(context: Context, id: Long) {
            val intent = Intent(context, HabitForegroundService::class.java)
                .setAction(ACTION_STOP_ALARM)
                .putExtra(EXTRA_HABIT_ID, id)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification = createNotification()
        val playingAlarm = intent?.action == ACTION_PLAY_ALARM
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val type = if (playingAlarm) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            else ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            startForeground(NOTIFICATION_ID, notification, type)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && playingAlarm) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        when (intent?.action) {
            ACTION_PLAY_ALARM -> startAlarmPlayback(
                intent.getLongExtra(EXTRA_HABIT_ID, 0),
                intent.getStringExtra(EXTRA_SOUND_URI).orEmpty()
            )
            ACTION_STOP_ALARM -> stopAlarmPlayback(intent.getLongExtra(EXTRA_HABIT_ID, 0))
        }
        return START_STICKY
    }

    private fun startAlarmPlayback(id: Long, soundUri: String) {
        stopAlarmPlayback(id)
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            val uri = soundUri.takeIf { it.isNotBlank() }?.let(Uri::parse)
                ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
            player.setDataSource(this, uri)
            player.isLooping = true
            player.prepare()
            player.start()
            alarmPlayers[id] = player
        } catch (e: Exception) {
            player.release()
            Log.e("HabitForegroundService", "Could not start alarm playback for habit $id", e)
        }
    }

    private fun stopAlarmPlayback(id: Long) {
        alarmPlayers.remove(id)?.let { player ->
            if (player.isPlaying) player.stop()
            player.release()
        }
    }

    override fun onDestroy() {
        alarmPlayers.keys.toList().forEach(::stopAlarmPlayback)
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_FG,
                "Habitura Active Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menjaga pengingat habit agar selalu aktif di latar belakang."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_FG)
            .setSmallIcon(R.drawable.ic_sprout)
            .setContentTitle("Habitura Berjalan")
            .setContentText("Tetap konsisten dan capai target habitmu hari ini!")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("Habitura Berjalan")
                    .bigText("Tetap konsisten dan capai target habitmu hari ini!")
            )
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
