package com.example.domain

import com.example.data.model.Account
import com.example.data.model.JournalEntry
import com.example.data.model.JournalEntryType
import com.example.data.model.JournalLine
import com.example.data.model.Loan
import com.example.data.model.LoanPayment
import com.example.data.model.LoanType
import com.example.data.model.Transaction
import com.example.data.model.TransactionType

data class JournalDraft(
    val entry: JournalEntry,
    val lines: List<JournalLine>
)

data class PeriodTotalsPoysha(
    val incomePoysha: Long,
    val expensePoysha: Long,
    val transferVolumePoysha: Long
) {
    val netSavingsPoysha: Long get() = Money.subtract(incomePoysha, expensePoysha)
}

/**
 * Pure double-entry accounting engine operating exclusively on integer poysha (Long).
 * Zero Android/UI dependencies so it is independently testable and UI-decoupled.
 */
object LedgerEngine {

    fun walletCode(accountId: Long) = "ASSET:WALLET:$accountId"
    fun incomeCode(categoryId: Long?) = "INCOME:${categoryId ?: "GENERAL"}"
    fun expenseCode(categoryId: Long?) = "EXPENSE:${categoryId ?: "GENERAL"}"
    fun loanReceivableCode(loanId: Long) = "ASSET:LOAN_RECEIVABLE:$loanId"
    fun loanPayableCode(loanId: Long) = "LIABILITY:LOAN_PAYABLE:$loanId"
    const val OPENING_BALANCE_EQUITY_CODE = "EQUITY:OPENING_BALANCE"

    /**
     * Validates that a set of journal lines strictly balances (sum(debits) == sum(credits) > 0).
     */
    fun verifyBalanced(lines: List<JournalLine>) {
        require(lines.size >= 2) { "Journal must contain at least 2 lines" }
        var totalDebit = 0L
        var totalCredit = 0L
        for (line in lines) {
            require(line.debitPoysha >= 0L && line.creditPoysha >= 0L) {
                "Journal line amounts must be non-negative"
            }
            require(!(line.debitPoysha > 0L && line.creditPoysha > 0L)) {
                "A single journal line cannot carry both debit and credit"
            }
            totalDebit = Money.add(totalDebit, line.debitPoysha)
            totalCredit = Money.add(totalCredit, line.creditPoysha)
        }
        require(totalDebit > 0L) { "Journal total must be greater than zero" }
        check(totalDebit == totalCredit) {
            "Unbalanced journal entry: debit=$totalDebit poysha != credit=$totalCredit poysha"
        }
    }

    fun isBalanced(lines: List<JournalLine>): Boolean = try {
        verifyBalanced(lines)
        true
    } catch (_: Exception) {
        false
    }

    fun draftForTransaction(tx: Transaction): JournalDraft {
        val amountPoysha = Money.toPoysha(tx.amount)
        require(amountPoysha > 0L) { "Transaction amount must be positive" }
        val (entryType, lines) = when (tx.type) {
            TransactionType.INCOME -> JournalEntryType.INCOME to listOf(
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = walletCode(tx.accountId),
                    walletAccountId = tx.accountId,
                    debitPoysha = amountPoysha,
                    memo = tx.note
                ),
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = incomeCode(tx.categoryId),
                    creditPoysha = amountPoysha,
                    memo = tx.note
                )
            )

            TransactionType.EXPENSE -> JournalEntryType.EXPENSE to listOf(
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = expenseCode(tx.categoryId),
                    debitPoysha = amountPoysha,
                    memo = tx.note
                ),
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = walletCode(tx.accountId),
                    walletAccountId = tx.accountId,
                    creditPoysha = amountPoysha,
                    memo = tx.note
                )
            )

            TransactionType.TRANSFER -> {
                val destId = requireNotNull(tx.toAccountId) { "Transfer requires destination account" }
                require(destId != tx.accountId) { "Transfer source and destination must differ" }
                JournalEntryType.TRANSFER to listOf(
                    JournalLine(
                        journalEntryId = 0,
                        ledgerAccountCode = walletCode(destId),
                        walletAccountId = destId,
                        debitPoysha = amountPoysha,
                        memo = tx.note
                    ),
                    JournalLine(
                        journalEntryId = 0,
                        ledgerAccountCode = walletCode(tx.accountId),
                        walletAccountId = tx.accountId,
                        creditPoysha = amountPoysha,
                        memo = tx.note
                    )
                )
            }
        }
        verifyBalanced(lines)
        return JournalDraft(
            entry = JournalEntry(
                entryType = entryType,
                referenceType = "TRANSACTION",
                referenceId = tx.id,
                description = tx.note.ifBlank { entryType.name },
                date = tx.date
            ),
            lines = lines
        )
    }

    fun draftForLoanCreation(loan: Loan): JournalDraft {
        val principalPoysha = Money.toPoysha(loan.principalAmount)
        require(principalPoysha > 0L) { "Loan principal must be positive" }
        val (entryType, lines) = if (loan.type == LoanType.LENT) {
            // Loan Given: Debit Loan Receivable, Credit Wallet
            JournalEntryType.LOAN_GIVEN to listOf(
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = loanReceivableCode(loan.id),
                    debitPoysha = principalPoysha,
                    memo = "Loan given to ${loan.personName}"
                ),
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = walletCode(loan.accountId),
                    walletAccountId = loan.accountId,
                    creditPoysha = principalPoysha,
                    memo = "Loan given to ${loan.personName}"
                )
            )
        } else {
            // Loan Received: Debit Wallet, Credit Loan Payable
            JournalEntryType.LOAN_RECEIVED to listOf(
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = walletCode(loan.accountId),
                    walletAccountId = loan.accountId,
                    debitPoysha = principalPoysha,
                    memo = "Loan received from ${loan.personName}"
                ),
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = loanPayableCode(loan.id),
                    creditPoysha = principalPoysha,
                    memo = "Loan received from ${loan.personName}"
                )
            )
        }
        verifyBalanced(lines)
        return JournalDraft(
            entry = JournalEntry(
                entryType = entryType,
                referenceType = "LOAN",
                referenceId = loan.id,
                description = "${entryType.name}: ${loan.personName}",
                date = loan.date
            ),
            lines = lines
        )
    }

    fun draftForLoanPayment(loan: Loan, payment: LoanPayment): JournalDraft {
        val amountPoysha = Money.toPoysha(payment.amount)
        require(amountPoysha > 0L) { "Payment amount must be positive" }
        val (entryType, lines) = if (loan.type == LoanType.LENT) {
            // Collecting lent principal: Debit Wallet, Credit Loan Receivable
            JournalEntryType.LOAN_COLLECTION to listOf(
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = walletCode(payment.accountId),
                    walletAccountId = payment.accountId,
                    debitPoysha = amountPoysha,
                    memo = "Collection from ${loan.personName}"
                ),
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = loanReceivableCode(loan.id),
                    creditPoysha = amountPoysha,
                    memo = "Collection from ${loan.personName}"
                )
            )
        } else {
            // Repaying borrowed principal: Debit Loan Payable, Credit Wallet
            JournalEntryType.LOAN_REPAYMENT to listOf(
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = loanPayableCode(loan.id),
                    debitPoysha = amountPoysha,
                    memo = "Repayment to ${loan.personName}"
                ),
                JournalLine(
                    journalEntryId = 0,
                    ledgerAccountCode = walletCode(payment.accountId),
                    walletAccountId = payment.accountId,
                    creditPoysha = amountPoysha,
                    memo = "Repayment to ${loan.personName}"
                )
            )
        }
        verifyBalanced(lines)
        return JournalDraft(
            entry = JournalEntry(
                entryType = entryType,
                referenceType = "LOAN_PAYMENT",
                referenceId = payment.id,
                description = "${entryType.name}: ${loan.personName}",
                date = payment.date
            ),
            lines = lines
        )
    }

    fun draftReversal(
        originalEntry: JournalEntry,
        originalLines: List<JournalLine>,
        reason: String,
        date: Long = System.currentTimeMillis()
    ): JournalDraft {
        val reversedLines = originalLines.map { line ->
            JournalLine(
                journalEntryId = 0,
                ledgerAccountCode = line.ledgerAccountCode,
                walletAccountId = line.walletAccountId,
                debitPoysha = line.creditPoysha,
                creditPoysha = line.debitPoysha,
                memo = "Reversal: ${line.memo}"
            )
        }
        verifyBalanced(reversedLines)
        return JournalDraft(
            entry = JournalEntry(
                entryType = JournalEntryType.REVERSAL,
                referenceType = originalEntry.referenceType,
                referenceId = originalEntry.referenceId,
                description = "Reversal of #${originalEntry.id}: $reason",
                date = date,
                reversalOfEntryId = originalEntry.id
            ),
            lines = reversedLines
        )
    }

    /**
     * Exact poysha wallet balance calculator from accounts, posted transactions, loans, and repayments.
     * Pending notifications are NEVER passed here, so they can never affect confirmed balances.
     */
    fun calculateWalletBalancesPoysha(
        accounts: List<Account>,
        transactions: List<Transaction>,
        loans: List<Loan>,
        payments: List<LoanPayment>
    ): Map<Long, Long> {
        val balances = mutableMapOf<Long, Long>()
        for (acc in accounts) {
            balances[acc.id] = Money.toPoysha(acc.initialBalance)
        }

        for (tx in transactions) {
            val amt = Money.toPoysha(tx.amount)
            when (tx.type) {
                TransactionType.INCOME -> {
                    balances[tx.accountId] = Money.add(balances[tx.accountId] ?: 0L, amt)
                }
                TransactionType.EXPENSE -> {
                    balances[tx.accountId] = Money.subtract(balances[tx.accountId] ?: 0L, amt)
                }
                TransactionType.TRANSFER -> {
                    balances[tx.accountId] = Money.subtract(balances[tx.accountId] ?: 0L, amt)
                    tx.toAccountId?.let { toId ->
                        balances[toId] = Money.add(balances[toId] ?: 0L, amt)
                    }
                }
            }
        }

        val loanMap = loans.associateBy { it.id }
        for (loan in loans) {
            val principal = Money.toPoysha(loan.principalAmount)
            val curr = balances[loan.accountId] ?: 0L
            balances[loan.accountId] = if (loan.type == LoanType.LENT) {
                Money.subtract(curr, principal)
            } else {
                Money.add(curr, principal)
            }
        }

        for (pmt in payments) {
            val loan = loanMap[pmt.loanId] ?: continue
            val amt = Money.toPoysha(pmt.amount)
            val curr = balances[pmt.accountId] ?: 0L
            balances[pmt.accountId] = if (loan.type == LoanType.LENT) {
                Money.add(curr, amt)
            } else {
                Money.subtract(curr, amt)
            }
        }

        return balances
    }

    /**
     * Exact poysha period totals. Transfers and loan principal entries are strictly excluded
     * from Income and Expense totals.
     */
    fun calculatePeriodTotalsPoysha(
        transactions: List<Transaction>,
        startMs: Long = Long.MIN_VALUE,
        endMs: Long = Long.MAX_VALUE
    ): PeriodTotalsPoysha {
        var income = 0L
        var expense = 0L
        var transfer = 0L
        for (tx in transactions) {
            if (tx.date < startMs || tx.date > endMs) continue
            if (tx.isLoanRelated) continue
            val amt = Money.toPoysha(tx.amount)
            when (tx.type) {
                TransactionType.INCOME -> income = Money.add(income, amt)
                TransactionType.EXPENSE -> expense = Money.add(expense, amt)
                TransactionType.TRANSFER -> transfer = Money.add(transfer, amt)
            }
        }
        return PeriodTotalsPoysha(income, expense, transfer)
    }

    fun calculateLoanRemainingPoysha(loan: Loan, payments: List<LoanPayment>): Long {
        val principal = Money.toPoysha(loan.principalAmount)
        val paid = payments
            .filter { it.loanId == loan.id }
            .fold(0L) { acc, p -> Money.add(acc, Money.toPoysha(p.amount)) }
        return (principal - paid).coerceAtLeast(0L)
    }
}
