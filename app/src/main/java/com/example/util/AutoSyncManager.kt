package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.model.PendingTransaction
import com.example.data.model.TransactionType
import com.example.service.AutoSyncActionReceiver
import org.json.JSONArray
import org.json.JSONObject

data class CustomSenderRule(
    val keyword: String,
    val label: String,
    val walletId: Long? = null
)

object AutoSyncManager {

    private const val PREFS_NAME = "takatracker_autosync_prefs"
    private const val KEY_ENABLED = "key_autosync_enabled"
    private const val KEY_AUTO_POST = "key_autosync_auto_post"
    private const val KEY_INSTANT_ALERT = "key_autosync_instant_alert"
    private const val KEY_AUTO_PAIR_TRANSFER = "key_autosync_auto_pair_transfer"
    private const val KEY_SEPARATE_FEE = "key_autosync_separate_fee"
    private const val KEY_LAST_SYNC_TIME = "key_autosync_last_time"
    private const val KEY_LAST_SOURCE = "key_autosync_last_source"
    private const val KEY_DETECTED_TOTAL = "key_autosync_detected_total"
    private const val KEY_LEARNED_MERCHANTS = "key_autosync_learned_merchants"
    private const val KEY_CUSTOM_RULES = "key_autosync_custom_rules"

    const val CHANNEL_ID = "takatracker_autosync_alerts"
    const val ACTION_APPROVE = "com.example.action.AUTOSYNC_APPROVE"
    const val ACTION_DISMISS = "com.example.action.AUTOSYNC_DISMISS"
    const val ACTION_UNDO = "com.example.action.AUTOSYNC_UNDO"
    const val EXTRA_PENDING_ID = "extra_pending_id"

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isAutoPostEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_POST, false)

    fun setAutoPostEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_POST, enabled).apply()
    }

    fun isInstantAlertEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_INSTANT_ALERT, true)

    fun setInstantAlertEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_INSTANT_ALERT, enabled).apply()
    }

    fun isAutoPairTransferEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_PAIR_TRANSFER, true)

    fun setAutoPairTransferEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_PAIR_TRANSFER, enabled).apply()
    }

    fun isSeparateFeeEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SEPARATE_FEE, false)

    fun setSeparateFeeEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SEPARATE_FEE, enabled).apply()
    }

    fun getLastSyncTime(context: Context): Long =
        prefs(context).getLong(KEY_LAST_SYNC_TIME, 0L)

    fun getLastSource(context: Context): String =
        prefs(context).getString(KEY_LAST_SOURCE, "").orEmpty()

    fun getDetectedTotal(context: Context): Int =
        prefs(context).getInt(KEY_DETECTED_TOTAL, 0)

    fun recordDetection(context: Context, sourceApp: String, timestamp: Long = System.currentTimeMillis()) {
        val currentCount = getDetectedTotal(context)
        prefs(context).edit()
            .putLong(KEY_LAST_SYNC_TIME, timestamp)
            .putString(KEY_LAST_SOURCE, sourceApp)
            .putInt(KEY_DETECTED_TOTAL, currentCount + 1)
            .apply()
    }

    // ---- On-device Merchant -> Category Learning ----

    fun learnMerchantCategory(context: Context, merchantKey: String, categoryId: Long) {
        val cleanKey = merchantKey.trim().lowercase()
        if (cleanKey.length < 2 || categoryId <= 0L) return
        val obj = readMerchantMap(context)
        obj.put(cleanKey, categoryId)
        prefs(context).edit().putString(KEY_LEARNED_MERCHANTS, obj.toString()).apply()
    }

    fun getLearnedCategoryId(context: Context, merchantKey: String): Long? {
        val cleanKey = merchantKey.trim().lowercase()
        if (cleanKey.length < 2) return null
        val obj = readMerchantMap(context)
        return if (obj.has(cleanKey)) obj.optLong(cleanKey).takeIf { it > 0L } else null
    }

    fun getLearnedRulesCount(context: Context): Int = readMerchantMap(context).length()

    fun clearLearnedRules(context: Context) {
        prefs(context).edit().remove(KEY_LEARNED_MERCHANTS).apply()
    }

    private fun readMerchantMap(context: Context): JSONObject {
        val raw = prefs(context).getString(KEY_LEARNED_MERCHANTS, null) ?: return JSONObject()
        return try { JSONObject(raw) } catch (_: Exception) { JSONObject() }
    }

    // ---- Custom Bank / App Sender Rules ----

    fun getCustomRules(context: Context): List<CustomSenderRule> {
        val raw = prefs(context).getString(KEY_CUSTOM_RULES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val kw = item.optString("keyword").trim()
                    if (kw.length < 2) continue
                    val label = item.optString("label").trim().ifBlank { kw }
                    val wid = if (item.has("walletId") && !item.isNull("walletId")) {
                        item.optLong("walletId").takeIf { it > 0L }
                    } else null
                    add(CustomSenderRule(keyword = kw, label = label, walletId = wid))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addCustomRule(context: Context, rule: CustomSenderRule) {
        val cleanKw = rule.keyword.trim()
        if (cleanKw.length < 2) return
        val existing = getCustomRules(context).filterNot { it.keyword.equals(cleanKw, ignoreCase = true) }
        saveCustomRules(context, existing + rule.copy(keyword = cleanKw, label = rule.label.trim().ifBlank { cleanKw }))
    }

    fun removeCustomRule(context: Context, keyword: String) {
        val updated = getCustomRules(context).filterNot { it.keyword.equals(keyword.trim(), ignoreCase = true) }
        saveCustomRules(context, updated)
    }

    private fun saveCustomRules(context: Context, rules: List<CustomSenderRule>) {
        val arr = JSONArray()
        rules.forEach { rule ->
            val obj = JSONObject()
            obj.put("keyword", rule.keyword)
            obj.put("label", rule.label)
            if (rule.walletId != null && rule.walletId > 0L) {
                obj.put("walletId", rule.walletId)
            }
            arr.put(obj)
        }
        prefs(context).edit().putString(KEY_CUSTOM_RULES, arr.toString()).apply()
    }

    // ---- Battery Optimization & Listener Access ----

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else true
    }

    fun openBatteryOptimizationSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            } catch (_: Exception) { }
        }
    }

    /**
     * Checks whether the user has granted Notification Listener access to our service.
     */
    fun isNotificationListenerEnabled(context: Context): Boolean {
        return try {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, com.example.service.BankNotificationListenerService::class.java)
            enabledListeners.contains(target.flattenToString()) ||
                enabledListeners.contains(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    fun openNotificationListenerSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            } catch (_: Exception) { }
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Auto-Sync Transaction Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Shows quick Add/Ignore/Undo prompts when bank or MFS transactions are detected"
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun showDetectionNotification(
        context: Context,
        pending: PendingTransaction,
        matchedWalletName: String?,
        autoPosted: Boolean
    ) {
        if (!isInstantAlertEnabled(context)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureNotificationChannel(context)

        val notificationId = (pending.id.takeIf { it > 0L }?.toInt() ?: (System.currentTimeMillis() % 100000).toInt())
        val prefix = when (pending.type) {
            TransactionType.INCOME -> "+"
            TransactionType.EXPENSE -> "-"
            TransactionType.TRANSFER -> "↔ "
        }
        val formattedAmt = CurrencyFormatter.format(pending.amount, false)
        val walletText = matchedWalletName ?: "Select Wallet"
        val title = if (autoPosted) {
            "Auto-Updated • ${pending.sourceApp}"
        } else {
            "${pending.sourceApp} Detected • $prefix$formattedAmt"
        }
        val body = if (autoPosted) {
            "$prefix$formattedAmt added to $walletText automatically. Tap Undo if wrong."
        } else {
            "$walletText • Tap Add to update wallet balance instantly."
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (autoPosted && pending.id > 0L) {
            val undoIntent = Intent(context, AutoSyncActionReceiver::class.java).apply {
                action = ACTION_UNDO
                putExtra(EXTRA_PENDING_ID, pending.id)
            }
            val undoPi = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 3,
                undoIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Undo", undoPi)
        } else if (!autoPosted && pending.id > 0L && pending.matchedAccountId != null) {
            val approveIntent = Intent(context, AutoSyncActionReceiver::class.java).apply {
                action = ACTION_APPROVE
                putExtra(EXTRA_PENDING_ID, pending.id)
            }
            val approvePi = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 1,
                approveIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dismissIntent = Intent(context, AutoSyncActionReceiver::class.java).apply {
                action = ACTION_DISMISS
                putExtra(EXTRA_PENDING_ID, pending.id)
            }
            val dismissPi = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 2,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            builder.addAction(0, "Add to $walletText", approvePi)
            builder.addAction(0, "Ignore", dismissPi)
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun cancelNotification(context: Context, pendingId: Long) {
        try {
            NotificationManagerCompat.from(context).cancel(pendingId.toInt())
        } catch (_: Exception) { }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
