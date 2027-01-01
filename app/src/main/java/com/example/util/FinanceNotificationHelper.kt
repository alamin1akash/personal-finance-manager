package com.example.util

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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Manages local notifications for Recurring Bills & EMI Reminders and
 * Smart Monthly Budget Alerts (80% warning & 100% exceeded).
 * Gracefully no-ops when POST_NOTIFICATIONS is not granted on Android 13+.
 */
object FinanceNotificationHelper {
    const val CHANNEL_BILLS = "my_finance_bills_reminders"
    const val CHANNEL_BUDGET_ALERTS = "my_finance_budget_alerts"
    private const val PREFS_NAME = "my_finance_alert_dedup"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val billsChannel = NotificationChannel(
            CHANNEL_BILLS,
            "Bills & EMI Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders for upcoming and overdue recurring bills and EMIs."
        }

        val budgetChannel = NotificationChannel(
            CHANNEL_BUDGET_ALERTS,
            "Budget Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when monthly category spending crosses 80% or 100% of your budget."
        }

        manager.createNotificationChannel(billsChannel)
        manager.createNotificationChannel(budgetChannel)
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

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Posts a deduplicated recurring bill reminder (at most once per bill per calendar day).
     */
    fun showBillReminderIfNeeded(
        context: Context,
        billId: Long,
        title: String,
        body: String
    ): Boolean {
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val prefKey = "bill_${billId}_$todayKey"
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(prefKey, false)) return false

        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val notification = NotificationCompat.Builder(context, CHANNEL_BILLS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(10_000 + (billId % 100_000).toInt(), notification)
            prefs.edit().putBoolean(prefKey, true).apply()
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Posts a deduplicated budget alert for (monthYear, categoryId, thresholdPct = 80 or 100).
     * Returns true if this is a fresh threshold crossing not previously alerted.
     */
    fun shouldAlertBudget(
        context: Context,
        monthYear: String,
        categoryId: Long,
        thresholdPct: Int
    ): Boolean {
        val prefKey = "budget_${monthYear}_${categoryId}_$thresholdPct"
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(prefKey, false)) return false
        prefs.edit().putBoolean(prefKey, true).apply()
        return true
    }

    fun showBudgetAlertNotification(
        context: Context,
        categoryId: Long,
        thresholdPct: Int,
        title: String,
        body: String
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        return try {
            val notifId = 20_000 + (categoryId % 10_000).toInt() * 2 + if (thresholdPct >= 100) 1 else 0
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
