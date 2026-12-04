package pk.farmapp.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Reminder alerts (M5). Reminders are stored as date "yyyy-MM-dd" + time
 * "HH:mm" (see Reminder in Models.kt). Scheduling uses AlarmManager
 * setExactAndAllowWhileIdle, falling back to the inexact
 * setAndAllowWhileIdle when the user has not granted the exact-alarm
 * permission (Android 12+). No WorkManager is used.
 *
 * Limitation: alarms do not survive a device reboot — there is no
 * BOOT_COMPLETED reschedule yet, so reminders set before a reboot will
 * not fire until they are re-saved.
 */
object ReminderScheduler {
    const val CHANNEL_ID = "farm_reminders"
    private const val ACTION_REMINDER = "pk.farmapp.ACTION_REMINDER"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "یاد دہانی",
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Farm reminders" }
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, reminder: Reminder) {
        val triggerAt = parseDateTime(reminder.date, reminder.time) ?: return
        if (triggerAt <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
            putExtra("reminderId", reminder.id)
            putExtra("title", reminder.title)
            putExtra("date", reminder.date)
            putExtra("time", reminder.time)
        }
        val pending = PendingIntent.getBroadcast(
            context, reminder.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun cancel(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
        }
        val pending = PendingIntent.getBroadcast(
            context, reminderId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
        pending.cancel()
    }

    private fun parseDateTime(date: String, time: String): Long? {
        return try {
            val f = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            f.parse("$date $time")?.time
        } catch (_: Exception) { null }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title").orEmpty()
        if (title.isEmpty()) return
        ReminderScheduler.createChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val date = intent.getStringExtra("date").orEmpty()
        val time = intent.getStringExtra("time").orEmpty()
        val detail = listOf(date, time).filter { it.isNotEmpty() }.joinToString(" • ")
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(detail)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(intent.getStringExtra("reminderId")?.hashCode() ?: 0, notification)
    }
}
