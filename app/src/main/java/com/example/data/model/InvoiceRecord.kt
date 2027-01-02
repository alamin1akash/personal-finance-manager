package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Persistent invoice/voucher record stored in Room SQLite (`personal_finance_manager.db`)
 * and synced with Supabase `public.invoices` when cloud sync is enabled.
 */
@Entity(
    tableName = "invoices",
    indices = [
        Index(value = ["invoiceNumber"], unique = true),
        Index(value = ["transactionId"]),
        Index(value = ["date"])
    ]
)
data class InvoiceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val transactionId: Long? = null,
    val userId: String? = null,
    val type: String, // INCOME, EXPENSE, TRANSFER
    val amountPoysha: Long,
    val date: Long,
    val categoryName: String = "",
    val accountName: String = "",
    val toAccountName: String = "",
    val note: String = "",
    val pdfFilePath: String? = null,
    val status: String = "SETTLED", // SETTLED, CANCELLED
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
