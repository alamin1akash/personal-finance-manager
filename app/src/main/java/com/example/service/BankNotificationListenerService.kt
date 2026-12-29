package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.database.AppDatabase
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import com.example.util.AutoSyncManager
import com.example.util.BankMessageParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Play-Policy-compliant real-time NotificationListenerService that captures bank & MFS
 * transaction alerts (both app notifications and SMS app alerts) purely on-device.
 * No SMS permissions required; OTP & promo messages are strictly rejected.
 */
class BankNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val appContext = applicationContext
        if (!AutoSyncManager.isEnabled(appContext)) return

        val pkg = sbn.packageName.orEmpty()
        // Never re-process our own notifications
        if (pkg == appContext.packageName) return

        val notification = sbn.notification ?: return
        // Skip ongoing or silent summary notifications
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

        val body = listOfNotNull(bigText?.takeIf { it.isNotBlank() }, text?.takeIf { it.isNotBlank() })
            .firstOrNull() ?: return

        val sender = listOf(title, subText.orEmpty()).firstOrNull { it.isNotBlank() }.orEmpty()

        if (!BankMessageParser.isSupportedSource(pkg, sender, body)) return

        val parsed = BankMessageParser.parse(
            senderTitle = sender,
            bodyText = body,
            packageName = pkg,
            timestamp = sbn.postTime
        ) ?: return

        serviceScope.launch {
            try {
                val db = AppDatabase.getDatabase(appContext, serviceScope)
                val dao = db.financeDao()
                val repo = FinanceRepository(dao)

                // Deduplicate against already seen alerts
                if (dao.getPendingByDedupKey(parsed.dedupKey) != null) return@launch

                val accounts = dao.getAllAccountsSnapshot().filter { !it.isArchived }
                val categories = dao.getAllCategoriesSnapshot()

                val matchedAccount = BankMessageParser.matchWallet(parsed, accounts)
                val suggestedCategory = BankMessageParser.suggestCategory(parsed, categories)

                val noteParts = mutableListOf<String>()
                if (parsed.merchantOrParty.isNotBlank()) noteParts.add(parsed.merchantOrParty)
                if (parsed.trxId.isNotBlank()) noteParts.add("TrxID: ${parsed.trxId}")
                if (parsed.fee > 0.0) noteParts.add("Fee: ${parsed.fee}")
                val note = noteParts.joinToString(" • ").ifBlank { "${parsed.sourceApp} Auto-Sync" }

                val shouldAutoPost = AutoSyncManager.isAutoPostEnabled(appContext) &&
                    parsed.confidence >= 80 &&
                    matchedAccount != null &&
                    parsed.type != TransactionType.TRANSFER

                val pending = PendingTransaction(
                    sourceApp = parsed.sourceApp,
                    senderTitle = parsed.senderTitle,
                    type = parsed.type,
                    amount = parsed.amount,
                    fee = parsed.fee,
                    matchedAccountId = matchedAccount?.id,
                    suggestedCategoryId = suggestedCategory?.id,
                    accountLast4 = parsed.accountLast4,
                    trxId = parsed.trxId,
                    reportedBalance = parsed.reportedBalance,
                    note = note,
                    snippet = parsed.snippet,
                    confidence = parsed.confidence,
                    status = PendingTxStatus.PENDING,
                    dedupKey = parsed.dedupKey,
                    detectedAt = sbn.postTime
                )

                val insertedId = dao.insertPendingTransaction(pending)
                if (insertedId <= 0L) return@launch // Ignored due to unique dedupKey

                val savedPending = pending.copy(id = insertedId)
                AutoSyncManager.recordDetection(appContext, parsed.sourceApp, sbn.postTime)

                if (shouldAutoPost) {
                    val result = repo.approvePendingTransaction(
                        pending = savedPending,
                        accountId = matchedAccount!!.id,
                        categoryId = suggestedCategory?.id,
                        markAsAutoPosted = true
                    )
                    if (result is com.example.data.repository.TransactionOperationResult.Success) {
                        AutoSyncManager.showDetectionNotification(
                            context = appContext,
                            pending = savedPending,
                            matchedWalletName = matchedAccount.name,
                            autoPosted = true
                        )
                        return@launch
                    }
                }

                // Otherwise notify user with 1-tap Add / Ignore actions
                AutoSyncManager.showDetectionNotification(
                    context = appContext,
                    pending = savedPending,
                    matchedWalletName = matchedAccount?.name,
                    autoPosted = false
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
