package com.example.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.Formatters

object NotificationHelper {
    const val CHANNEL_PERIODIC = "masroof_periodic_reminders"
    const val CHANNEL_EVENING = "masroof_evening_summary"
    const val NOTIF_ID_PERIODIC = 1001
    const val NOTIF_ID_EVENING = 1002
    const val EXTRA_OPEN_ROUTE = "open_route"
    const val ROUTE_SUMMARY = "summary"
    const val ROUTE_HOME = "home"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val periodicChannel = NotificationChannel(
                CHANNEL_PERIODIC,
                context.getString(R.string.notif_channel_periodic),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.settings_periodic_subtitle)
            }

            val eveningChannel = NotificationChannel(
                CHANNEL_EVENING,
                context.getString(R.string.notif_channel_evening),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.settings_evening_subtitle)
            }

            manager.createNotificationChannel(periodicChannel)
            manager.createNotificationChannel(eveningChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showPeriodicReminder(context: Context) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, ROUTE_HOME)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_PERIODIC,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_PERIODIC)
            .setSmallIcon(R.drawable.ic_stat_wallet)
            .setContentTitle(context.getString(R.string.notif_periodic_title))
            .setContentText(context.getString(R.string.notif_periodic_body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_PERIODIC, notification)
    }

    fun showEveningSummary(
        context: Context,
        totalToday: Double,
        countToday: Int,
        currencySymbol: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, ROUTE_SUMMARY)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_EVENING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (countToday > 0) {
            context.getString(
                R.string.notif_evening_body_amount,
                Formatters.formatCurrency(totalToday, currencySymbol),
                countToday
            )
        } else {
            context.getString(R.string.notif_evening_body_zero)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_EVENING)
            .setSmallIcon(R.drawable.ic_stat_wallet)
            .setContentTitle(context.getString(R.string.notif_evening_title))
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_EVENING, notification)
    }
}
