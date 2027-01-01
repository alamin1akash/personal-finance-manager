package com.example.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.database.AppDatabase
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.FinanceNotificationHelper
import com.example.util.ThemePreferenceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager job that checks active Recurring Bills & EMIs and posts
 * local reminder notifications when due soon or overdue.
 */
class FinanceReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val dao = AppDatabase.getDatabase(applicationContext, dbScope).financeDao()
            val lang = ThemePreferenceManager.getLanguage(applicationContext)
            val isBn = lang == AppLanguage.BN
            val bills = dao.getActiveRecurringBillsSnapshot()
            val now = System.currentTimeMillis()

            for (bill in bills) {
                val days = bill.daysUntilDue(now)
                if (days <= bill.reminderDaysBefore) {
                    val amountText = CurrencyFormatter.format(bill.amount, isBn)
                    val billName = bill.displayTitle(isBn)
                    val title = when {
                        days < 0 -> if (isBn) "মেয়াদোত্তীর্ণ বিল: $billName" else "Overdue Bill: $billName"
                        days == 0 -> if (isBn) "আজকের বিল: $billName" else "Due Today: $billName"
                        else -> if (isBn) "আসন্ন বিল: $billName" else "Upcoming Bill: $billName"
                    }
                    val body = when {
                        days < 0 -> if (isBn) {
                            "${CurrencyFormatter.toBengaliDigits((-days).toString())} দিন আগে বাকি ছিল • $amountText"
                        } else {
                            "Overdue by ${-days} day(s) • $amountText"
                        }
                        days == 0 -> if (isBn) {
                            "আজ পরিশোধের শেষ তারিখ • $amountText"
                        } else {
                            "Due today • $amountText"
                        }
                        else -> if (isBn) {
                            "${CurrencyFormatter.toBengaliDigits(days.toString())} দিন বাকি • $amountText"
                        } else {
                            "Due in $days day(s) • $amountText"
                        }
                    }
                    FinanceNotificationHelper.showBillReminderIfNeeded(
                        context = applicationContext,
                        billId = bill.id,
                        title = title,
                        body = body
                    )
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "my_finance_recurring_bill_reminders"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<FinanceReminderWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
