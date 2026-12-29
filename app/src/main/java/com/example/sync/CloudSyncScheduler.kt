package com.example.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.cloud.SupabaseConfig
import java.util.concurrent.TimeUnit

enum class SyncUiBadgeState {
    NOT_CONFIGURED,
    OFFLINE,
    PENDING,
    SYNCING,
    SYNCED,
    FAILED,
    CONFLICT
}

object CloudSyncScheduler {
    private const val PERIODIC_WORK_NAME = "finance_manager_periodic_cloud_sync"
    private const val IMMEDIATE_WORK_NAME = "finance_manager_immediate_cloud_sync"

    fun schedulePeriodicSync(context: Context) {
        if (!SupabaseConfig.isConfigured) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(30, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun triggerImmediateSync(context: Context) {
        if (!SupabaseConfig.isConfigured) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
        WorkManager.getInstance(context).cancelUniqueWork(IMMEDIATE_WORK_NAME)
    }

    fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun resolveBadgeState(
        isBackendConfigured: Boolean,
        isOnline: Boolean,
        isSyncing: Boolean,
        conflictCount: Int,
        failedCount: Int,
        pendingCount: Int
    ): SyncUiBadgeState = when {
        !isBackendConfigured -> SyncUiBadgeState.NOT_CONFIGURED
        conflictCount > 0 -> SyncUiBadgeState.CONFLICT
        isSyncing -> SyncUiBadgeState.SYNCING
        failedCount > 0 -> SyncUiBadgeState.FAILED
        !isOnline -> SyncUiBadgeState.OFFLINE
        pendingCount > 0 -> SyncUiBadgeState.PENDING
        else -> SyncUiBadgeState.SYNCED
    }
}
