package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val arabicLocale = Locale.forLanguageTag("ar")
    private val amountFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))

    fun formatAmount(amount: Double): String {
        return amountFormat.format(abs(amount))
    }

    fun formatCurrency(amount: Double, currencySymbol: String): String {
        return "${formatAmount(amount)} $currencySymbol"
    }

    fun formatTime12h(timestampMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val suffix = if (hour24 < 12) "ص" else "م"
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
    }

    fun formatHourMinute12h(hour24: Int, minute: Int): String {
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val suffix = if (hour24 < 12) "صباحاً" else "مساءً"
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
    }

    fun formatFullArabicDate(timestampMs: Long): String {
        val formatter = SimpleDateFormat("EEEE، d MMMM", arabicLocale)
        return formatter.format(Date(timestampMs))
    }

    fun formatShortDayName(timestampMs: Long): String {
        val formatter = SimpleDateFormat("EEE", arabicLocale)
        return formatter.format(Date(timestampMs))
    }

    fun formatDayHeader(timestampMs: Long): String {
        val todayStart = startOfDay(System.currentTimeMillis())
        val yesterdayStart = addDays(todayStart, -1)
        val targetStart = startOfDay(timestampMs)
        return when (targetStart) {
            todayStart -> "اليوم"
            yesterdayStart -> "أمس"
            else -> formatFullArabicDate(timestampMs)
        }
    }

    fun startOfDay(timestampMs: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestampMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun addDays(timestampMs: Long, days: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestampMs
            add(Calendar.DAY_OF_YEAR, days)
        }.timeInMillis
    }

    fun dayBounds(timestampMs: Long): Pair<Long, Long> {
        val start = startOfDay(timestampMs)
        val end = addDays(start, 1)
        return start to end
    }

    fun formatPercent(value: Float): String {
        val pct = (value * 100f).toInt().coerceIn(0, 100)
        return "$pct%"
    }
}
