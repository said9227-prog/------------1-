package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * API-24-compatible UTC epoch-day and calendar utilities.
 * Avoids java.time (API 26+) so minSdk 24 works without desugaring.
 */
object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L
    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return toEpochDay(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }

    fun toEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val cal = Calendar.getInstance(UTC).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis / MILLIS_PER_DAY
    }

    fun epochDayToUtcMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun utcMillisToEpochDay(utcMillis: Long): Long {
        val cal = Calendar.getInstance(UTC).apply { timeInMillis = utcMillis }
        return toEpochDay(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }

    /**
     * Converts an epochDay to a local-time trigger timestamp at the given hour:minute.
     */
    fun epochDayToLocalTriggerMillis(epochDay: Long, hour: Int, minute: Int): Long {
        val utcCal = Calendar.getInstance(UTC).apply { timeInMillis = epochDay * MILLIS_PER_DAY }
        val localCal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    fun daysUntil(expiryEpochDay: Long, fromEpochDay: Long = todayEpochDay()): Long {
        return expiryEpochDay - fromEpochDay
    }

    fun formatFullDate(epochDay: Long?): String {
        if (epochDay == null) return ""
        val cal = Calendar.getInstance(UTC).apply { timeInMillis = epochDay * MILLIS_PER_DAY }
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { timeZone = UTC }
        return sdf.format(cal.time)
    }

    fun formatMonthYear(epochDay: Long?): String {
        if (epochDay == null) return ""
        val cal = Calendar.getInstance(UTC).apply { timeInMillis = epochDay * MILLIS_PER_DAY }
        val sdf = SimpleDateFormat("MM/yyyy", Locale.US).apply { timeZone = UTC }
        return sdf.format(cal.time)
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatDurationMs(durationMs: Long?): String {
        if (durationMs == null || durationMs <= 0L) return "00:00"
        val totalSec = durationMs / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatRemainingArabic(days: Long): String = when {
        days < -1 -> "منتهي منذ ${-days} يوم"
        days == -1L -> "منتهي منذ يوم واحد"
        days == 0L -> "ينتهي اليوم"
        days == 1L -> "متبقي يوم واحد"
        days == 2L -> "متبقي يومان"
        days in 3..10 -> "متبقي $days أيام"
        else -> "متبقي $days يومًا"
    }
}
