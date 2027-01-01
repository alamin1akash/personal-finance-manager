package com.example.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.util.AppUpdateChecker
import com.example.util.FinanceNotificationHelper

/**
 * Fires automatically when Android finishes installing an updated APK over the existing app.
 * Cleans up cached APK files, marks the app to open directly on the Home screen,
 * and relaunches MainActivity automatically (with notification fallback if background start is restricted).
 */
class PackageReplacedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        AppUpdateChecker.clearCachedUpdateApk(context)
        AppUpdateChecker.markOpenHomeAfterUpdate(context)

        val relaunchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            putExtra(AppUpdateChecker.EXTRA_OPEN_HOME_AFTER_UPDATE, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val launchedDirectly = try {
            context.startActivity(relaunchIntent)
            true
        } catch (_: Exception) {
            false
        }

        if (!launchedDirectly) {
            postUpdatedFallbackNotification(context, relaunchIntent)
        }
    }

    private fun postUpdatedFallbackNotification(context: Context, relaunchIntent: Intent) {
        FinanceNotificationHelper.ensureChannels(context)
        if (!FinanceNotificationHelper.hasNotificationPermission(context)) return

        val pendingIntent = PendingIntent.getActivity(
            context,
            90_001,
            relaunchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val installedVer = AppUpdateChecker.getInstalledVersionName(context, "")
        val verSuffix = if (installedVer.isNotBlank()) " v$installedVer" else ""

        val notification = NotificationCompat.Builder(context, FinanceNotificationHelper.CHANNEL_BUDGET_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("My Finance updated$verSuffix")
            .setContentText("Tap to open your Home dashboard.")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(90_001, notification)
        } catch (_: SecurityException) {
            // Notification permission unavailable
        }
    }
}
