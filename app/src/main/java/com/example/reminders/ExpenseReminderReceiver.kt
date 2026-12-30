package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppDatabase
import com.example.data.SettingsRepository
import com.example.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class ExpenseReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ReminderScheduler.ACTION_PERIODIC_REMINDER -> {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                // Respect quiet hours: notify only between 9:00 AM and 9:00 PM
                if (hour in 9..21) {
                    NotificationHelper.showPeriodicReminder(context)
                }
            }

            ReminderScheduler.ACTION_EVENING_SUMMARY -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = AppDatabase.getInstance(context)
                        val settings = SettingsRepository(context).getCurrentSettings()
                        val (startMs, endMs) = Formatters.dayBounds(System.currentTimeMillis())
                        val total = db.expenseDao().getTotalInRange(startMs, endMs)
                        val count = db.expenseDao().getCountInRange(startMs, endMs)

                        NotificationHelper.showEveningSummary(
                            context = context,
                            totalToday = total,
                            countToday = count,
                            currencySymbol = settings.currencySymbol
                        )

                        // Reschedule for tomorrow at the user's configured time
                        if (settings.eveningEnabled) {
                            ReminderScheduler.scheduleEvening(
                                context = context,
                                hour = settings.eveningHour,
                                minute = settings.eveningMinute
                            )
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
