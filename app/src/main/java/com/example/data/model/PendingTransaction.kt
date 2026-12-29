package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PendingTxStatus {
    PENDING,
    APPROVED,
    AUTO_POSTED,
    DISMISSED
}

@Entity(
    tableName = "pending_transactions",
    indices = [Index(value = ["dedupKey"], unique = true)]
)
data class PendingTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceApp: String,
    val senderTitle: String,
    val type: TransactionType,
    val amount: Double,
    val fee: Double = 0.0,
    val matchedAccountId: Long? = null,
    val matchedToAccountId: Long? = null,
    val suggestedCategoryId: Long? = null,
    val accountLast4: String = "",
    val trxId: String = "",
    val reportedBalance: Double? = null,
    val note: String = "",
    val snippet: String = "",
    val confidence: Int = 80,
    val status: PendingTxStatus = PendingTxStatus.PENDING,
    val dedupKey: String,
    val detectedAt: Long = System.currentTimeMillis(),
    val merchantKey: String = "",
    val postedTransactionId: Long? = null,
    val feeTransactionId: Long? = null
)
