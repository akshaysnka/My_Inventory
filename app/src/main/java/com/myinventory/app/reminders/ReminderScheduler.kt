package com.myinventory.app.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.nextTrigger
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderScheduler(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences("scheduler", Context.MODE_PRIVATE)

    /** Cancels every alarm this app set before, then schedules the next firing of each enabled reminder. */
    fun scheduleAll(reminders: List<Reminder>, now: LocalDateTime = LocalDateTime.now()) {
        prefs.getStringSet(KEY_IDS, emptySet())!!.forEach { cancel(it.toLong()) }
        val scheduled = mutableSetOf<String>()
        for (r in reminders) {
            val at = nextTrigger(r, now) ?: continue
            val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val pi = pendingIntent(r.id)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            }
            scheduled += r.id.toString()
        }
        prefs.edit().putStringSet(KEY_IDS, scheduled).apply()
    }

    private fun cancel(id: Long) = alarms.cancel(pendingIntent(id))

    private fun pendingIntent(id: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            id.toInt(),
            Intent(context, ReminderReceiver::class.java).putExtra(ReminderReceiver.EXTRA_ID, id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    companion object {
        private const val KEY_IDS = "scheduled_ids"
        const val CHANNEL_ID = "reminders"

        fun createChannel(context: Context) {
            val channel = NotificationChannel(CHANNEL_ID, "Grocery reminders", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Your scheduled inventory check reminders" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
