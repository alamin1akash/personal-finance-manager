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
                val repo = FinanceRepository(dao, db.ledgerDao(), db)
                val pending = dao.getPendingById(pendingId)

                if (pending != null) {
                    when (action) {
                        AutoSyncManager.ACTION_APPROVE -> {
                            val accId = pending.matchedAccountId
                            if (pending.status == PendingTxStatus.PENDING && accId != null) {
                                val feeCatId = dao.getAllCategoriesSnapshot().firstOrNull {
                                    it.type == com.example.data.model.CategoryType.EXPENSE &&
                                        (it.name.contains("other", ignoreCase = true) || it.name.contains("utilit", ignoreCase = true))
                                }?.id
                                repo.approvePendingTransaction(
                                    pending = pending,
                                    accountId = accId,
                                    categoryId = pending.suggestedCategoryId,
                                    markAsAutoPosted = false,
                                    recordFeeSeparately = AutoSyncManager.isSeparateFeeEnabled(appContext),
                                    feeCategoryId = feeCatId
                                )
                            }
                        }
                        AutoSyncManager.ACTION_DISMISS -> {
                            if (pending.status == PendingTxStatus.PENDING) {
                                dao.updatePendingTransaction(pending.copy(status = PendingTxStatus.DISMISSED))
                            }
                        }
                        AutoSyncManager.ACTION_UNDO -> {
                            if (pending.status == PendingTxStatus.AUTO_POSTED || pending.status == PendingTxStatus.APPROVED) {
                                repo.undoPostedPendingTransaction(pending)
                            }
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
