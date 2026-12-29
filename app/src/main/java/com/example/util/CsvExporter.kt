package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.Account
import com.example.data.model.Category
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    fun exportTransactions(
        context: Context,
        transactions: List<Transaction>,
        accountsMap: Map<Long, Account>,
        categoriesMap: Map<Long, Category>,
        isBengali: Boolean = false
    ): Boolean {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(exportDir, "Finance_Manager_Transactions_$timestamp.csv")

            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val writer = file.bufferedWriter()

            // Header
            writer.write("ID,Date,Type,Amount (BDT),Category,Account,To Account,Note\n")

            for (tx in transactions) {
                val dateStr = dateFormat.format(Date(tx.date))
                val typeStr = when (tx.type) {
                    TransactionType.INCOME -> if (isBengali) "আয়" else "Income"
                    TransactionType.EXPENSE -> if (isBengali) "ব্যয়" else "Expense"
                    TransactionType.TRANSFER -> if (isBengali) "ট্রান্সফার" else "Transfer"
                }
                val categoryName = tx.categoryId?.let { id ->
                    val cat = categoriesMap[id]
                    if (isBengali) cat?.nameBn ?: cat?.name else cat?.name
                } ?: if (tx.type == TransactionType.TRANSFER) (if (isBengali) "ট্রান্সফার" else "Transfer") else "-"

                val accountName = accountsMap[tx.accountId]?.let { acc ->
                    if (isBengali) acc.nameBn else acc.name
                } ?: "ID: ${tx.accountId}"

                val toAccountName = tx.toAccountId?.let { id ->
                    val acc = accountsMap[id]
                    if (isBengali) acc?.nameBn ?: acc?.name else acc?.name
                } ?: "-"

                val escapedNote = "\"" + tx.note.replace("\"", "\"\"") + "\""

                writer.write("${tx.id},$dateStr,$typeStr,${tx.amount},\"$categoryName\",\"$accountName\",\"$toAccountName\",$escapedNote\n")
            }

            writer.flush()
            writer.close()

            // Share via Intent
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "Finance Manager Transactions Export")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, if (isBengali) "CSV ফাইল শেয়ার করুন" else "Share CSV File").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
