package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.database.AppDatabase
import com.example.data.model.PendingTxStatus
import com.example.data.repository.FinanceRepository
import com.example.util.AutoSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles 1-tap "Add" / "Ignore" actions directly from the system notification shade.
 */
class AutoSyncActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingId = intent.getLongExtra(AutoSyncManager.EXTRA_PENDING_ID, -1L)
        if (pendingId <= 0L) return

        val action = intent.action ?: return
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val appContext = context.applicationContext
                val db = AppDatabase.getDatabase(appContext, scope)
                val dao = db.financeDao()
                val repo = FinanceRepository(dao)
                val pending = dao.getPendingById(pendingId)

                if (pending != null && pending.status == PendingTxStatus.PENDING) {
                    when (action) {
                        AutoSyncManager.ACTION_APPROVE -> {
                            val accId = pending.matchedAccountId
                            if (accId != null) {
                                repo.approvePendingTransaction(
                                    pending = pending,
                                    accountId = accId,
                                    categoryId = pending.suggestedCategoryId,
                                    markAsAutoPosted = false
                                )
                            }
                        }
                        AutoSyncManager.ACTION_DISMISS -> {
                            dao.updatePendingTransaction(pending.copy(status = PendingTxStatus.DISMISSED))
                        }
                    }
                }
                AutoSyncManager.cancelNotification(appContext, pendingId)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
