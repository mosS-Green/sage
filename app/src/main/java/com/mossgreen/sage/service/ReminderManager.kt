package com.mossgreen.sage.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import java.util.Locale

object ReminderManager {

    fun scheduleReminder(
        context: Context,
        hour: Int,
        minute: Int,
        message: String
    ): Result<String> {
        if (hour !in 0..23 || minute !in 0..59) {
            return Result.failure(IllegalArgumentException("Invalid time format. Use 24h HHMM (0000-2359)"))
        }

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        var tomorrow = false
        if (target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
            tomorrow = true
        }

        val reminderText = message.trim().ifEmpty { "Reminder" }
        val formattedTime = String.format(Locale.US, "%02d:%02d", hour, minute)

        val requestCode = (System.currentTimeMillis() and 0x7FFFFFFFL).toInt()
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMINDER
            putExtra(ReminderReceiver.EXTRA_MESSAGE, reminderText)
            putExtra(ReminderReceiver.EXTRA_TIME, formattedTime)
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = target.timeInMillis
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }

        val suffix = if (tomorrow) " (tomorrow)" else ""
        return Result.success("$formattedTime$suffix")
    }
}
