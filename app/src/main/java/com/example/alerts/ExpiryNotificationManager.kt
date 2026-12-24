package com.example.alerts

import android.Manifest
import android.app.AlarmManager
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
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.data.local.AlertLevel
import com.example.data.local.ExpiryAlertSettingsEntity
import com.example.data.local.ExpiryEvaluator
import com.example.data.local.NahbalDatabase
import com.example.data.local.NotificationHistoryEntity
import com.example.data.local.ProductListItem
import com.example.data.local.ScheduledExpiryAlertEntity
import com.example.util.DateUtils
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

object ExpiryNotificationManager {
    const val CHANNEL_EXPIRY_ALERTS = "nahbal_expiry_alerts"
    const val CHANNEL_MONITOR_STATUS = "nahbal_monitor_status"
    const val EXTRA_PRODUCT_ID = "extra_product_id"
    const val STATUS_NOTIFICATION_ID = 900_001
    private const val NEXT_ALARM_REQUEST_CODE = 800_001
    private const val PERIODIC_WORK_NAME = "nahbal_expiry_periodic_check"
    private const val IMMEDIATE_WORK_NAME = "nahbal_expiry_immediate_check"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alertsChannel = NotificationChannel(
                CHANNEL_EXPIRY_ALERTS,
                context.getString(R.string.channel_expiry_alerts_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_expiry_alerts_desc)
                enableVibration(true)
            }
            val statusChannel = NotificationChannel(
                CHANNEL_MONITOR_STATUS,
                context.getString(R.string.channel_monitor_status_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_monitor_status_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(alertsChannel)
            nm.createNotificationChannel(statusChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isAlertChannelEnabled(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = nm.getNotificationChannel(CHANNEL_EXPIRY_ALERTS) ?: return true
            return ch.importance != NotificationManager.IMPORTANCE_NONE
        }
        return true
    }

    fun schedulePeriodicMonitoring(context: Context) {
        try {
            val request = PeriodicWorkRequestBuilder<ExpiryMonitorWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } catch (_: IllegalStateException) {
            // Safe fallback for unit test contexts without initialized WorkManager
        }
    }

    fun enqueueImmediateCheck(context: Context) {
        try {
            val request = OneTimeWorkRequestBuilder<ExpiryMonitorWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        } catch (_: IllegalStateException) {
        }
    }

    /**
     * Rebuilds scheduled_expiry_alerts table, checks due/missed alerts with strict deduplication,
     * sends Android notifications, updates optional status notification, and arms a single
     * consolidated AlarmManager wake-up for the earliest upcoming alert.
     */
    suspend fun evaluateAndDispatchAlerts(context: Context): Int = withContext(Dispatchers.IO) {
        ensureChannels(context)
        val db = NahbalDatabase.getInstance(context)
        val alertDao = db.alertDao()
        val productDao = db.productDao()

        val settings = alertDao.getSettings() ?: ExpiryAlertSettingsEntity().also {
            alertDao.upsertSettings(it)
        }

        val products = productDao.getAllProductsWithExpiry()
        val today = DateUtils.todayEpochDay()
        val nowMillis = System.currentTimeMillis()

        // Rebuild unified schedule table
        alertDao.clearAllScheduled()

        if (!settings.alertsEnabled) {
            cancelNextConsolidatedAlarm(context)
            updatePersistentStatusNotification(context, settings, products.size, 0)
            return@withContext 0
        }

        val upcomingSchedule = mutableListOf<ScheduledExpiryAlertEntity>()
        var sentCount = 0
        var nearExpiryCount = 0

        for (item in products) {
            val expiryDay = item.product.expiryDateEpochDay ?: continue
            val eval = ExpiryEvaluator.evaluate(expiryDay, settings, today)
            if (eval.level != AlertLevel.VALID) {
                nearExpiryCount++
            }

            // Schedule future trigger thresholds for this product
            val thresholds = buildThresholds(settings, expiryDay)
            thresholds.forEach { (level, triggerDay) ->
                val triggerMillis = DateUtils.epochDayToLocalTriggerMillis(
                    triggerDay,
                    settings.checkHour,
                    settings.checkMinute
                )
                val alreadySent = alertDao.countHistoryEntry(item.product.id, level.name, expiryDay) > 0
                if (triggerMillis > nowMillis && !alreadySent) {
                    upcomingSchedule += ScheduledExpiryAlertEntity(
                        productId = item.product.id,
                        alertLevel = level.name,
                        expiryDateEpochDay = expiryDay,
                        scheduledEpochDay = triggerDay,
                        triggerTimeMillis = triggerMillis,
                        isTriggered = false
                    )
                }
            }

            // Check if current level requires immediate alert (deduplicated strictly by product + level + expiryDate)
            val shouldAlertNow = when (eval.level) {
                AlertLevel.VALID -> false
                AlertLevel.EXPIRED -> settings.expiredAlertEnabled
                else -> true
            }

            if (shouldAlertNow) {
                val alreadySent = alertDao.countHistoryEntry(item.product.id, eval.level.name, expiryDay) > 0
                if (!alreadySent) {
                    val title = buildAlertTitle(eval.level)
                    val message = buildAlertBody(item, eval.daysRemaining ?: 0L, expiryDay)
                    val insertedId = alertDao.insertHistory(
                        NotificationHistoryEntity(
                            productId = item.product.id,
                            supplierId = item.product.supplierId,
                            productNameSnapshot = displayProductName(item),
                            supplierNameSnapshot = item.supplierName,
                            alertLevel = eval.level.name,
                            expiryDateEpochDay = expiryDay,
                            daysRemaining = eval.daysRemaining ?: 0L,
                            title = title,
                            message = message,
                            sentAtMillis = nowMillis,
                            isRead = false
                        )
                    )
                    if (insertedId > 0L) {
                        postProductExpiryNotification(context, item.product.id, insertedId.toInt(), title, message)
                        sentCount++
                    }
                }
            }
        }

        if (upcomingSchedule.isNotEmpty()) {
            alertDao.insertScheduledAlerts(upcomingSchedule)
        }

        // Arm single consolidated AlarmManager trigger for the earliest upcoming alert
        val nextPending = alertDao.getNextPendingAlert(nowMillis)
        if (nextPending != null) {
            scheduleNextConsolidatedAlarm(context, nextPending.triggerTimeMillis, settings.exactAlarmEnabled)
        } else {
            cancelNextConsolidatedAlarm(context)
        }

        updatePersistentStatusNotification(context, settings, products.size, nearExpiryCount)
        sentCount
    }

    private fun buildThresholds(
        settings: ExpiryAlertSettingsEntity,
        expiryDay: Long
    ): List<Pair<AlertLevel, Long>> = buildList {
        if (settings.earlyAlertDays > 0) {
            add(AlertLevel.EARLY to (expiryDay - settings.earlyAlertDays))
        }
        if (settings.importantDays > 0) {
            add(AlertLevel.IMPORTANT to (expiryDay - settings.importantDays))
        }
        if (settings.urgentDays > 0) {
            add(AlertLevel.URGENT to (expiryDay - settings.urgentDays))
        }
        if (settings.criticalDays > 0) {
            add(AlertLevel.CRITICAL to (expiryDay - settings.criticalDays))
        }
        if (settings.expiredAlertEnabled) {
            add(AlertLevel.EXPIRED to (expiryDay + 1L))
        }
    }

    private fun displayProductName(item: ProductListItem): String {
        val base = when {
            item.product.nameAr.isNotBlank() && item.product.nameEn.isNotBlank() ->
                "${item.product.nameAr} - ${FormatUtils.ltr(item.product.nameEn)}"
            item.product.nameAr.isNotBlank() -> item.product.nameAr
            else -> FormatUtils.ltr(item.product.nameEn)
        }
        val strength = FormatUtils.formatStrength(item.product.strengthValue, item.product.strengthUnit)
        return if (strength.isNotBlank()) "$base $strength" else base
    }

    private fun buildAlertTitle(level: AlertLevel): String = when (level) {
        AlertLevel.EXPIRED -> "تنبيه: صنف منتهي الصلاحية"
        AlertLevel.CRITICAL -> "تنبيه شديد الأهمية: ينتهي قريبًا جدًا"
        AlertLevel.URGENT -> "تنبيه عاجل: صنف قريب من الانتهاء"
        AlertLevel.IMPORTANT -> "تنبيه مهم: اقتراب انتهاء الصلاحية"
        AlertLevel.EARLY -> "تنبيه مبكر: متابعة صلاحية صنف"
        AlertLevel.VALID -> "حالة الصلاحية"
    }

    private fun buildAlertBody(item: ProductListItem, daysRemaining: Long, expiryDay: Long): String {
        val expiryStr = FormatUtils.ltr(DateUtils.formatFullDate(expiryDay))
        val remStr = DateUtils.formatRemainingArabic(daysRemaining)
        return "الصنف: ${displayProductName(item)}\nالمورد: ${item.supplierName}\nتاريخ الانتهاء: $expiryStr • $remStr"
    }

    private fun postProductExpiryNotification(
        context: Context,
        productId: Long,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context) || !isAlertChannelEnabled(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_PRODUCT_ID, productId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (productId.hashCode() and 0x7FFFFF) + notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_EXPIRY_ALERTS)
            .setSmallIcon(R.drawable.ic_nahbal_stat)
            .setContentTitle(title)
            .setContentText(body.lines().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId.coerceAtLeast(1000), notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently — safe no-op
        }
    }

    fun updatePersistentStatusNotification(
        context: Context,
        settings: ExpiryAlertSettingsEntity,
        monitoredCount: Int,
        nearExpiryCount: Int
    ) {
        val nm = NotificationManagerCompat.from(context)
        if (!settings.persistentStatusNotification || !settings.alertsEnabled || !hasNotificationPermission(context)) {
            nm.cancel(STATUS_NOTIFICATION_ID)
            return
        }

        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            STATUS_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val text = "الأصناف المراقبة: $monitoredCount • القريبة من الانتهاء: $nearExpiryCount"
        val notification = NotificationCompat.Builder(context, CHANNEL_MONITOR_STATUS)
            .setSmallIcon(R.drawable.ic_nahbal_stat)
            .setContentTitle("NAHBAL PHARMA — نظام مراقبة الصلاحية يعمل")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            nm.notify(STATUS_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    private fun scheduleNextConsolidatedAlarm(
        context: Context,
        triggerAtMillis: Long,
        exactPreferred: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ExpiryAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            NEXT_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            val canUseExact = exactPreferred &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms())
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    fun cancelNextConsolidatedAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ExpiryAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            NEXT_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }
}
