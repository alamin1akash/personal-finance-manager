package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class JournalEntryType {
    OPENING_BALANCE,
    INCOME,
    EXPENSE,
    TRANSFER,
    LOAN_GIVEN,
    LOAN_RECEIVED,
    LOAN_COLLECTION,
    LOAN_REPAYMENT,
    REVERSAL,
    ADJUSTMENT
}

/**
 * Immutable double-entry journal header.
 * Posted journals are never silently edited; corrections create a REVERSAL + new entry.
 */
@Entity(
    tableName = "journal_entries",
    indices = [
        Index(value = ["referenceType", "referenceId"]),
        Index(value = ["date"])
    ]
)
data class JournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryType: JournalEntryType,
    val referenceType: String, // "TRANSACTION", "LOAN", "LOAN_PAYMENT", "ACCOUNT"
    val referenceId: Long,
    val description: String,
    val date: Long,
    val reversalOfEntryId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Individual debit or credit line belonging to a JournalEntry.
 * Stored strictly in integer minor units (poysha).
 * Invariant: sum(debitPoysha) == sum(creditPoysha) per journalEntryId.
 */
@Entity(
    tableName = "journal_lines",
    indices = [
        Index(value = ["journalEntryId"]),
        Index(value = ["ledgerAccountCode"]),
        Index(value = ["walletAccountId"])
    ]
)
data class JournalLine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journalEntryId: Long,
    val ledgerAccountCode: String,
    val walletAccountId: Long? = null,
    val debitPoysha: Long = 0L,
    val creditPoysha: Long = 0L,
    val memo: String = ""
)

/**
 * Immutable audit trail recording edits, corrections, and deletions on transactions.
 */
@Entity(
    tableName = "transaction_revisions",
    indices = [Index(value = ["transactionId"])]
)
data class TransactionRevision(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: Long,
    val action: String, // "EDIT", "DELETE", "REVERSAL"
    val previousType: String,
    val previousAmountPoysha: Long,
    val previousAccountId: Long,
    val previousToAccountId: Long? = null,
    val previousCategoryId: Long? = null,
    val previousNote: String = "",
    val newAmountPoysha: Long? = null,
    val newNote: String? = null,
    val journalReversalEntryId: Long? = null,
    val reason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Subcategory linked to a parent Category.
 */
@Entity(
    tableName = "subcategories",
    indices = [Index(value = ["categoryId"])]
)
data class SubCategory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val name: String,
    val nameBn: String = name
)
