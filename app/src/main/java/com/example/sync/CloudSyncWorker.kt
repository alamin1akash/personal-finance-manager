package com.example.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.cloud.PhoneAuthManager
import com.example.cloud.SecureSessionStore
import com.example.cloud.SupabaseConfig
import com.example.data.database.AppDatabase
import com.example.data.repository.FamilyAndSyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Network-aware WorkManager worker that drains the local Room Sync Outbox to Supabase
 * with exponential backoff retry and device-revocation checks.
 */
class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!SupabaseConfig.isConfigured) {
            // Backend not configured; nothing to sync and do not fail noisily.
            return Result.success()
        }

        val sessionStore = SecureSessionStore(applicationContext)
        val authManager = PhoneAuthManager(sessionStore)
        if (authManager.getCurrentSession() == null || !sessionStore.getLastSyncEnabled()) {
            return Result.success()
        }

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val db = AppDatabase.getDatabase(applicationContext, scope)
        val deviceId = sessionStore.getOrCreateDeviceId()
        val gateway = SupabaseSyncGatewayImpl(
            authManager = authManager,
            financeDao = db.financeDao(),
            ledgerDao = db.ledgerDao()
        )
        val repo = FamilyAndSyncRepository(
            ledgerDao = db.ledgerDao(),
            syncGateway = gateway,
            database = db,
            deviceIdProvider = { deviceId }
        )

        return repo.processOutboxSync(deviceId).fold(
            onSuccess = { Result.success() },
            onFailure = { error ->
                if (error.message?.contains("DEVICE_REVOKED") == true) {
                    // Do not endlessly retry a revoked device
                    Result.failure()
                } else {
                    Result.retry()
                }
            }
        )
    }
}
