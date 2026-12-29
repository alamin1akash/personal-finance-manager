package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class LoanType {
    LENT,      // Money lent to someone (User expects to collect it: পাওনা)
    BORROWED   // Money borrowed from someone (User expects to repay it: দেনা)
}

enum class LoanStatus {
    ACTIVE,
    SETTLED
}

@Entity(tableName = "loans")
data class Loan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val phone: String = "",
    val type: LoanType,
    val principalAmount: Double,
    val paidAmount: Double = 0.0,
    val accountId: Long, // Initial account from which money was lent, or into which borrowed money was deposited
    val dueDate: Long? = null,
    val note: String = "",
    val status: LoanStatus = LoanStatus.ACTIVE,
    val date: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
) {
    val remainingAmount: Double
        get() {
            val principalPoysha = com.example.domain.Money.toPoysha(principalAmount)
            val paidPoysha = com.example.domain.Money.toPoysha(paidAmount)
            return com.example.domain.Money.fromPoysha((principalPoysha - paidPoysha).coerceAtLeast(0L))
        }

    val progress: Float
        get() {
            val principalPoysha = com.example.domain.Money.toPoysha(principalAmount)
            val paidPoysha = com.example.domain.Money.toPoysha(paidAmount)
            return if (principalPoysha > 0L) {
                (paidPoysha.toDouble() / principalPoysha.toDouble()).toFloat().coerceIn(0f, 1f)
            } else 1f
        }
}
