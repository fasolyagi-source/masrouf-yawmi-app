package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.UserSettings
import java.util.Calendar

object ReminderScheduler {
    const val ACTION_PERIODIC_REMINDER = "com.example.action.PERIODIC_REMINDER"
    const val ACTION_EVENING_SUMMARY = "com.example.action.EVENING_SUMMARY"

    private const val REQUEST_PERIODIC = 2001
    private const val REQUEST_EVENING = 2002

    fun applySettings(context: Context, settings: UserSettings) {
        if (settings.periodicEnabled) {
            schedulePeriodic(context, settings.periodicIntervalHours)
        } else {
            cancelPeriodic(context)
        }

        if (settings.eveningEnabled) {
            scheduleEvening(context, settings.eveningHour, settings.eveningMinute)
        } else {
            cancelEvening(context)
        }
    }

    fun schedulePeriodic(context: Context, intervalHours: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = createPendingIntent(context, ACTION_PERIODIC_REMINDER, REQUEST_PERIODIC)
        val intervalMs = intervalHours.coerceIn(1, 6) * 60L * 60L * 1000L
        val triggerAt = System.currentTimeMillis() + intervalMs

        alarmManager.cancel(pendingIntent)
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            intervalMs,
            pendingIntent
        )
    }

    fun cancelPeriodic(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(createPendingIntent(context, ACTION_PERIODIC_REMINDER, REQUEST_PERIODIC))
    }

    fun scheduleEvening(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = createPendingIntent(context, ACTION_EVENING_SUMMARY, REQUEST_EVENING)

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis + 10_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.cancel(pendingIntent)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            target.timeInMillis,
            pendingIntent
        )
    }

    fun cancelEvening(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(createPendingIntent(context, ACTION_EVENING_SUMMARY, REQUEST_EVENING))
    }

    private fun createPendingIntent(
        context: Context,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, ExpenseReminderReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
