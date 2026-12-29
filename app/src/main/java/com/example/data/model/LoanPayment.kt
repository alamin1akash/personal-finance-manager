package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "loan_payments")
data class LoanPayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loanId: Long,
    val amount: Double,
    val accountId: Long, // Account used for repayment or collection
    val date: Long = System.currentTimeMillis(),
    val note: String = ""
)
