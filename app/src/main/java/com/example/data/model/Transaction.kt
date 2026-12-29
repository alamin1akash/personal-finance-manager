package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER
}

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val amount: Double,
    val accountId: Long, // Source account (or destination for direct income)
    val toAccountId: Long? = null, // Only used when type == TRANSFER
    val categoryId: Long? = null, // Nullable for transfers
    val date: Long = System.currentTimeMillis(),
    val note: String = "",
    val isLoanRelated: Boolean = false,
    val loanId: Long? = null
)
