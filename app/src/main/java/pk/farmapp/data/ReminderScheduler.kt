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
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Reminder alerts (M5). Reminders are stored as date "yyyy-MM-dd" + time
 * "HH:mm" (see Reminder in Models.kt). Scheduling uses AlarmManager
 * setExactAndAllowWhileIdle, falling back to the inexact
 * setAndAllowWhileIdle when the user has not granted the exact-alarm
 * permission (Android 12+). No WorkManager is used.
 *
 * #4 (reboot survival): alarms do NOT survive a device reboot, so every
 * successful save() snapshots the pending reminders to SharedPreferences
 * (persistSnapshot) and BootReceiver re-arms them on BOOT_COMPLETED.
 * Import/restore also re-arm via rescheduleAll (see Store.kt).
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

    /** #4: re-arm every pending (not done) reminder — used after a reboot
     *  (BootReceiver) and after import/restore. schedule() itself skips
     *  reminders whose time is already past, so old ones never fire late.
     *  TEACHER FIX: each reminder is guarded on its own — one bad entry
     *  must not abort the rest of the list. */
    fun rescheduleAll(context: Context, reminders: List<Reminder>) {
        reminders.filter { !it.done }.forEach {
            try { schedule(context, it) } catch (_: Exception) { }
        }
    }

    // ---- reboot snapshot (SharedPreferences, light JSON) ----
    private const val SNAP_PREFS = "farm_reminder_snapshot"
    private const val SNAP_KEY = "reminders"

    /** #4: snapshot the pending reminders after every successful save, so
     *  BootReceiver can re-arm them without a ViewModel or the data file.
     *  Only id/title/date/time are stored — done reminders are skipped. */
    fun persistSnapshot(context: Context, reminders: List<Reminder>) {
        try {
            val arr = JSONArray()
            reminders.filter { !it.done }.forEach { r ->
                arr.put(JSONObject().apply {
                    put("id", r.id); put("title", r.title)
                    put("date", r.date); put("time", r.time)
                })
            }
            context.getSharedPreferences(SNAP_PREFS, Context.MODE_PRIVATE)
                .edit().putString(SNAP_KEY, arr.toString()).apply()
        } catch (_: Exception) { }
    }

    /** #4: read the snapshot back (BootReceiver). Bad/missing data → empty. */
    fun readSnapshot(context: Context): List<Reminder> {
        return try {
            val raw = context.getSharedPreferences(SNAP_PREFS, Context.MODE_PRIVATE)
                .getString(SNAP_KEY, null) ?: return emptyList()
            val arr = JSONArray(raw)
            val out = mutableListOf<Reminder>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Reminder(
                        id = o.optString("id", ""), title = o.optString("title", ""),
                        date = o.optString("date", ""), time = o.optString("time", "08:00")
                    )
                )
            }
            out.filter { it.id.isNotEmpty() && it.title.isNotEmpty() && it.date.isNotEmpty() }
        } catch (_: Exception) { emptyList() }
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

/** #4: alarms die on reboot — re-arm the snapshotted reminders when the
 *  device finishes booting. The snapshot is refreshed on every save, so
 *  the list is never older than the last change. Vivo/others may still
 *  block the receiver unless Autostart is on (see testing checklist). */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            ReminderScheduler.rescheduleAll(context, ReminderScheduler.readSnapshot(context))
        } catch (_: Exception) { }
    }
}
