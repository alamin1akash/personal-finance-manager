package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.dao.FinanceDao
import com.example.data.dao.LedgerDao
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.InvoiceRecord
import com.example.data.model.JournalEntry
import com.example.data.model.JournalLine
import com.example.data.model.Loan
import com.example.data.model.LoanPayment
import com.example.data.model.LoanStatus
import com.example.data.model.LoanType
import com.example.data.model.P2pPaymentRequest
import com.example.data.model.P2pQrHelper
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.RecurringBill
import com.example.data.model.SavingsGoal
import com.example.data.model.SubCategory
import com.example.data.model.SyncOutboxItem
import com.example.data.model.SyncStatus
import com.example.data.model.Transaction
import com.example.data.model.TransactionRevision
import com.example.data.model.TransactionType
import com.example.domain.JournalDraft
import com.example.domain.LedgerEngine
import com.example.domain.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf

sealed interface TransactionOperationResult {
    data class Success(val id: Long) : TransactionOperationResult
    data class InsufficientFunds(
        val accountName: String,
        val availableBalance: Double,
        val requestedAmount: Double
    ) : TransactionOperationResult
    data class Error(val message: String) : TransactionOperationResult
}

/**
 * Full database snapshot used for password-protected, encrypted local backup & restore.
 */
data class FinanceBackupSnapshot(
    val formatVersion: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val accounts: List<Account>,
    val categories: List<Category>,
    val subCategories: List<SubCategory> = emptyList(),
    val transactions: List<Transaction>,
    val loans: List<Loan>,
    val loanPayments: List<LoanPayment>,
    val budgets: List<Budget>,
    val savingsGoals: List<SavingsGoal>,
    val pendingTransactions: List<PendingTransaction>,
    val journalEntries: List<JournalEntry> = emptyList(),
    val journalLines: List<JournalLine> = emptyList(),
    val transactionRevisions: List<TransactionRevision> = emptyList(),
    val invoices: List<InvoiceRecord> = emptyList(),
    val p2pRequests: List<P2pPaymentRequest> = emptyList()
)

class FinanceRepository(
    private val dao: FinanceDao,
    private val ledgerDao: LedgerDao? = null,
    private val database: AppDatabase? = null
) {

    val allAccounts: Flow<List<Account>> = dao.getAllAccounts()
    val archivedAccounts: Flow<List<Account>> = dao.getArchivedAccounts()
    val allCategories: Flow<List<Category>> = dao.getAllCategories()
    val allTransactions: Flow<List<Transaction>> = dao.getAllTransactions()
    val allLoans: Flow<List<Loan>> = dao.getAllLoans()
    val allLoanPayments: Flow<List<LoanPayment>> = dao.getAllLoanPayments()
    val allBudgets: Flow<List<Budget>> = dao.getAllBudgets()
    val allSavingsGoals: Flow<List<SavingsGoal>> = dao.getAllSavingsGoals()
    val allRecurringBills: Flow<List<RecurringBill>> = dao.getAllRecurringBills()
    val pendingTransactions: Flow<List<PendingTransaction>> = dao.getPendingTransactions()
    val allPendingTransactions: Flow<List<PendingTransaction>> = dao.getAllPendingTransactions()
    val pendingCount: Flow<Int> = dao.getPendingCount()

    val allJournalEntries: Flow<List<JournalEntry>> =
        ledgerDao?.getAllJournalEntries() ?: emptyFlow()
    val allRevisions: Flow<List<TransactionRevision>> =
        ledgerDao?.getAllRevisions() ?: emptyFlow()
    val allSubCategories: Flow<List<SubCategory>> =
        ledgerDao?.getAllSubCategories() ?: emptyFlow()
    val pendingOutboxCount: Flow<Int> =
        ledgerDao?.getPendingOutboxCount() ?: flowOf(0)
    val allInvoices: Flow<List<InvoiceRecord>> = dao.getAllInvoices()
    val allP2pRequests: Flow<List<P2pPaymentRequest>> = dao.getAllP2pRequests()

    fun getRecentTransactions(limit: Int): Flow<List<Transaction>> =
        dao.getRecentTransactions(limit)

    fun getCategoriesByType(type: CategoryType): Flow<List<Category>> =
        dao.getCategoriesByType(type)

    fun getBudgetsForMonth(monthYear: String): Flow<List<Budget>> =
        dao.getBudgetsForMonth(monthYear)

    fun getPaymentsForLoan(loanId: Long): Flow<List<LoanPayment>> =
        dao.getPaymentsForLoan(loanId)

    fun getRevisionsForTransaction(transactionId: Long): Flow<List<TransactionRevision>> =
        ledgerDao?.getRevisionsForTransaction(transactionId) ?: emptyFlow()

    private suspend fun <T> runAtomic(block: suspend () -> T): T {
        return if (database != null) {
            database.withTransaction { block() }
        } else {
            block()
        }
    }

    private suspend fun postJournal(draft: JournalDraft): Long? {
        val ld = ledgerDao ?: return null
        LedgerEngine.verifyBalanced(draft.lines)
        return ld.insertJournalWithLines(draft.entry, draft.lines)
    }

    private suspend fun reverseActiveJournal(
        referenceType: String,
        referenceId: Long,
        reason: String
    ): Long? {
        val ld = ledgerDao ?: return null
        val active = ld.getLatestActiveEntry(referenceType, referenceId) ?: return null
        if (ld.getReversalForEntry(active.id) != null) return null
        val lines = ld.getLinesForEntry(active.id)
        if (lines.size < 2) return null
        val reversalDraft = LedgerEngine.draftReversal(active, lines, reason)
        return ld.insertJournalWithLines(reversalDraft.entry, reversalDraft.lines)
    }

    private val syncOutboxDeviceId: String = "local-device"
    var isCloudSyncEnabledProvider: () -> Boolean = { false }

    private suspend fun enqueueOutbox(entityType: String, entityId: Long, operation: String, summary: String) {
        // Defense-in-depth: NEVER enqueue raw notification/SMS snippets for cloud upload.
        if (entityType == "PENDING_TRANSACTION" || entityType == "NOTIFICATION_SNIPPET" || entityType == "RAW_SMS") {
            return
        }
        val ld = ledgerDao ?: return
        val status = if (isCloudSyncEnabledProvider()) SyncStatus.PENDING_SYNC else SyncStatus.LOCAL_ONLY
        ld.insertOutboxItem(
            SyncOutboxItem(
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                payloadJson = """{"type":"$entityType","id":$entityId,"op":"$operation","summary":"${escapeJson(summary)}"}""",
                syncStatus = status,
                operationId = java.util.UUID.randomUUID().toString(),
                deviceId = syncOutboxDeviceId,
                localVersion = 1
            )
        )
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"").take(160)

    /**
     * Exact integer-poysha wallet balance calculator.
     * Pending notification records are strictly excluded from confirmed balances.
     */
    suspend fun calculateAccountBalancePoysha(
        accountId: Long,
        excludeTransactionId: Long? = null
    ): Long {
        val account = dao.getAccountById(accountId) ?: return 0L
        val transactions = dao.getAllTransactionsSnapshot().filter {
            excludeTransactionId == null || it.id != excludeTransactionId
        }
        val loans = dao.getAllLoansSnapshot()
        val payments = dao.getAllLoanPaymentsSnapshot()
        val map = LedgerEngine.calculateWalletBalancesPoysha(
            accounts = listOf(account),
            transactions = transactions,
            loans = loans,
            payments = payments
        )
        return map[accountId] ?: Money.toPoysha(account.initialBalance)
    }

    // Calculate live available balance for a specific account (returns BDT Double at boundary)
    suspend fun calculateAccountBalance(accountId: Long, excludeTransactionId: Long? = null): Double {
        return Money.fromPoysha(calculateAccountBalancePoysha(accountId, excludeTransactionId))
    }

    // Accounts (Enforces Single Active Cash Wallet rule at repository layer)
    suspend fun hasActiveCashAccount(excludeAccountId: Long? = null): Boolean {
        return dao.getAllAccountsSnapshot().any {
            !it.isArchived && it.type == AccountType.CASH && (excludeAccountId == null || it.id != excludeAccountId)
        }
    }

    suspend fun insertAccount(account: Account): Long = runAtomic {
        if (!account.isArchived && account.type == AccountType.CASH && hasActiveCashAccount()) {
            throw IllegalStateException("Cash is a single wallet option. Multiple or sub-cash accounts are not allowed.")
        }
        val id = dao.insertAccount(account)
        enqueueOutbox("ACCOUNT", id, "UPSERT", account.name)
        id
    }

    suspend fun updateAccount(account: Account) = runAtomic {
        if (!account.isArchived && account.type == AccountType.CASH && hasActiveCashAccount(excludeAccountId = account.id)) {
            throw IllegalStateException("Cash is a single wallet option. Another active Cash wallet already exists.")
        }
        dao.updateAccount(account)
        enqueueOutbox("ACCOUNT", account.id, "UPSERT", account.name)
    }

    suspend fun archiveAccount(account: Account) = runAtomic {
        dao.updateAccount(account.copy(isArchived = true))
        enqueueOutbox("ACCOUNT", account.id, "UPSERT", "ARCHIVE ${account.name}")
    }

    suspend fun restoreAccount(account: Account) = runAtomic {
        if (account.type == AccountType.CASH && hasActiveCashAccount(excludeAccountId = account.id)) {
            throw IllegalStateException("Cash is a single wallet option. Another active Cash wallet already exists.")
        }
        dao.updateAccount(account.copy(isArchived = false))
        enqueueOutbox("ACCOUNT", account.id, "UPSERT", "RESTORE ${account.name}")
    }

    suspend fun countLinkedRecordsForAccount(accountId: Long): Int {
        val txCount = dao.getAllTransactionsSnapshot().count {
            it.accountId == accountId || it.toAccountId == accountId
        }
        val loanCount = dao.getAllLoansSnapshot().count { it.accountId == accountId }
        val paymentCount = dao.getAllLoanPaymentsSnapshot().count { it.accountId == accountId }
        return txCount + loanCount + paymentCount
    }

    suspend fun deleteAccount(account: Account) = runAtomic {
        dao.deleteAccount(account)
        enqueueOutbox("ACCOUNT", account.id, "DELETE", account.name)
    }

    // Categories & Subcategories
    suspend fun insertCategory(category: Category): Long = dao.insertCategory(category)
    suspend fun updateCategory(category: Category) = dao.updateCategory(category)
    suspend fun deleteCategory(category: Category) = dao.deleteCategory(category)
    suspend fun insertSubCategory(subCategory: SubCategory): Long =
        ledgerDao?.insertSubCategory(subCategory) ?: 0L

    // Record Income with atomic double-entry posting (Debit Wallet, Credit Income)
    suspend fun recordIncome(
        amount: Double,
        accountId: Long,
        categoryId: Long?,
        date: Long,
        note: String
    ): TransactionOperationResult {
        val amountPoysha = Money.toPoysha(amount)
        if (amountPoysha <= 0L) {
            return TransactionOperationResult.Error("Amount must be greater than zero")
        }
        if (date <= 0L) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        return runAtomic {
            val exactAmount = Money.fromPoysha(amountPoysha)
            val tx = Transaction(
                type = TransactionType.INCOME,
                amount = exactAmount,
                accountId = accountId,
                categoryId = categoryId,
                date = date,
                note = note
            )
            val id = dao.insertTransaction(tx)
            val savedTx = tx.copy(id = id)
            postJournal(LedgerEngine.draftForTransaction(savedTx))
            persistInvoiceForTransaction(savedTx)
            enqueueOutbox("TRANSACTION", id, "UPSERT", "INCOME $amountPoysha")
            TransactionOperationResult.Success(id)
        }
    }

    // Record Expense with STRICT poysha balance check & atomic double-entry (Debit Expense, Credit Wallet)
    suspend fun recordExpense(
        amount: Double,
        accountId: Long,
        categoryId: Long?,
        date: Long,
        note: String
    ): TransactionOperationResult {
        val amountPoysha = Money.toPoysha(amount)
        if (amountPoysha <= 0L) {
            return TransactionOperationResult.Error("Amount must be greater than zero")
        }
        if (date <= 0L) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        return runAtomic {
            val availablePoysha = calculateAccountBalancePoysha(accountId)
            if (amountPoysha > availablePoysha) {
                val account = dao.getAccountById(accountId)
                return@runAtomic TransactionOperationResult.InsufficientFunds(
                    accountName = account?.name ?: "Account",
                    availableBalance = Money.fromPoysha(availablePoysha),
                    requestedAmount = Money.fromPoysha(amountPoysha)
                )
            }
            val exactAmount = Money.fromPoysha(amountPoysha)
            val tx = Transaction(
                type = TransactionType.EXPENSE,
                amount = exactAmount,
                accountId = accountId,
                categoryId = categoryId,
                date = date,
                note = note
            )
            val id = dao.insertTransaction(tx)
            val savedTx = tx.copy(id = id)
            postJournal(LedgerEngine.draftForTransaction(savedTx))
            persistInvoiceForTransaction(savedTx)
            enqueueOutbox("TRANSACTION", id, "UPSERT", "EXPENSE $amountPoysha")
            TransactionOperationResult.Success(id)
        }
    }

    // Transfer between accounts with STRICT poysha check & atomic double-entry (Debit Dest, Credit Source)
    suspend fun executeTransfer(
        fromAccountId: Long,
        toAccountId: Long,
        amount: Double,
        date: Long,
        note: String
    ): TransactionOperationResult {
        val amountPoysha = Money.toPoysha(amount)
        if (amountPoysha <= 0L) {
            return TransactionOperationResult.Error("Amount must be greater than zero")
        }
        if (date <= 0L) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        if (fromAccountId == toAccountId) {
            return TransactionOperationResult.Error("Source and destination accounts must be different")
        }
        return runAtomic {
            val availablePoysha = calculateAccountBalancePoysha(fromAccountId)
            if (amountPoysha > availablePoysha) {
                val account = dao.getAccountById(fromAccountId)
                return@runAtomic TransactionOperationResult.InsufficientFunds(
                    accountName = account?.name ?: "Source Account",
                    availableBalance = Money.fromPoysha(availablePoysha),
                    requestedAmount = Money.fromPoysha(amountPoysha)
                )
            }
            val exactAmount = Money.fromPoysha(amountPoysha)
            val transferTx = Transaction(
                type = TransactionType.TRANSFER,
                amount = exactAmount,
                accountId = fromAccountId,
                toAccountId = toAccountId,
                date = date,
                note = note.ifBlank { "Account Transfer" }
            )
            val id = dao.insertTransaction(transferTx)
            val savedTx = transferTx.copy(id = id)
            postJournal(LedgerEngine.draftForTransaction(savedTx))
            persistInvoiceForTransaction(savedTx)
            enqueueOutbox("TRANSACTION", id, "UPSERT", "TRANSFER $amountPoysha")
            TransactionOperationResult.Success(id)
        }
    }

    suspend fun insertTransaction(transaction: Transaction): Long = runAtomic {
        require(transaction.date > 0L) { "Transaction date is mandatory" }
        val amountPoysha = Money.toPoysha(transaction.amount)
        val exactTx = transaction.copy(amount = Money.fromPoysha(amountPoysha))
        val id = dao.insertTransaction(exactTx)
        if (amountPoysha > 0L) {
            postJournal(LedgerEngine.draftForTransaction(exactTx.copy(id = id)))
        }
        enqueueOutbox("TRANSACTION", id, "UPSERT", exactTx.type.name)
        id
    }

    suspend fun updateTransactionWithValidation(
        updatedTx: Transaction,
        reason: String = "User edit"
    ): TransactionOperationResult {
        if (updatedTx.date <= 0L) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        val newAmountPoysha = Money.toPoysha(updatedTx.amount)
        if (newAmountPoysha <= 0L) {
            return TransactionOperationResult.Error("Amount must be greater than zero")
        }
        if (updatedTx.type == TransactionType.TRANSFER) {
            val destId = updatedTx.toAccountId
            if (destId == null) {
                return TransactionOperationResult.Error("Destination account required")
            }
            if (destId == updatedTx.accountId) {
                return TransactionOperationResult.Error("Source and destination accounts must be different")
            }
        }
        return runAtomic {
            if (updatedTx.type == TransactionType.EXPENSE || updatedTx.type == TransactionType.TRANSFER) {
                val availablePoysha = calculateAccountBalancePoysha(
                    updatedTx.accountId,
                    excludeTransactionId = updatedTx.id
                )
                if (newAmountPoysha > availablePoysha) {
                    val account = dao.getAccountById(updatedTx.accountId)
                    return@runAtomic TransactionOperationResult.InsufficientFunds(
                        accountName = account?.name ?: "Account",
                        availableBalance = Money.fromPoysha(availablePoysha),
                        requestedAmount = Money.fromPoysha(newAmountPoysha)
                    )
                }
            }
            val previous = dao.getTransactionById(updatedTx.id)
            val reversalId = if (previous != null) {
                reverseActiveJournal("TRANSACTION", previous.id, reason)
            } else null

            val normalizedTx = updatedTx.copy(amount = Money.fromPoysha(newAmountPoysha))
            dao.updateTransaction(normalizedTx)
            postJournal(LedgerEngine.draftForTransaction(normalizedTx))

            if (previous != null) {
                ledgerDao?.insertRevision(
                    TransactionRevision(
                        transactionId = previous.id,
                        action = "EDIT",
                        previousType = previous.type.name,
                        previousAmountPoysha = Money.toPoysha(previous.amount),
                        previousAccountId = previous.accountId,
                        previousToAccountId = previous.toAccountId,
                        previousCategoryId = previous.categoryId,
                        previousNote = previous.note,
                        newAmountPoysha = newAmountPoysha,
                        newNote = normalizedTx.note,
                        journalReversalEntryId = reversalId,
                        reason = reason
                    )
                )
            }
            enqueueOutbox("TRANSACTION", normalizedTx.id, "UPSERT", "EDIT $newAmountPoysha")
            TransactionOperationResult.Success(normalizedTx.id)
        }
    }

    suspend fun deleteTransaction(transaction: Transaction, reason: String = "User delete") = runAtomic {
        val reversalId = reverseActiveJournal("TRANSACTION", transaction.id, reason)
        ledgerDao?.insertRevision(
            TransactionRevision(
                transactionId = transaction.id,
                action = "DELETE",
                previousType = transaction.type.name,
                previousAmountPoysha = Money.toPoysha(transaction.amount),
                previousAccountId = transaction.accountId,
                previousToAccountId = transaction.toAccountId,
                previousCategoryId = transaction.categoryId,
                previousNote = transaction.note,
                journalReversalEntryId = reversalId,
                reason = reason
            )
        )
        dao.deleteTransaction(transaction)
        enqueueOutbox("TRANSACTION", transaction.id, "DELETE", "DELETE")
    }

    suspend fun deleteTransactionById(id: Long, reason: String = "User delete") = runAtomic {
        val existing = dao.getTransactionById(id)
        if (existing != null) {
            deleteTransaction(existing, reason)
        } else {
            dao.deleteTransactionById(id)
        }
    }

    // Loans (Debit Loan Receivable / Credit Wallet, or Debit Wallet / Credit Loan Payable)
    suspend fun recordLoanCreation(
        personName: String,
        phone: String,
        type: LoanType,
        principalAmount: Double,
        accountId: Long,
        date: Long,
        dueDate: Long? = null,
        note: String = ""
    ): TransactionOperationResult {
        val principalPoysha = Money.toPoysha(principalAmount)
        if (principalPoysha <= 0L) {
            return TransactionOperationResult.Error("Principal amount must be greater than zero")
        }
        if (date <= 0L) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        return runAtomic {
            if (type == LoanType.LENT) {
                val availablePoysha = calculateAccountBalancePoysha(accountId)
                if (principalPoysha > availablePoysha) {
                    val account = dao.getAccountById(accountId)
                    return@runAtomic TransactionOperationResult.InsufficientFunds(
                        accountName = account?.name ?: "Account",
                        availableBalance = Money.fromPoysha(availablePoysha),
                        requestedAmount = Money.fromPoysha(principalPoysha)
                    )
                }
            }
            val loan = Loan(
                personName = personName,
                phone = phone,
                type = type,
                principalAmount = Money.fromPoysha(principalPoysha),
                paidAmount = 0.0,
                accountId = accountId,
                dueDate = dueDate,
                note = note,
                date = date
            )
            val id = dao.insertLoan(loan)
            postJournal(LedgerEngine.draftForLoanCreation(loan.copy(id = id)))
            enqueueOutbox("LOAN", id, "UPSERT", "${type.name} $principalPoysha")
            TransactionOperationResult.Success(id)
        }
    }

    suspend fun insertLoan(loan: Loan): Long = runAtomic {
        require(loan.date > 0L) { "Loan date is mandatory" }
        val id = dao.insertLoan(loan)
        if (Money.toPoysha(loan.principalAmount) > 0L) {
            postJournal(LedgerEngine.draftForLoanCreation(loan.copy(id = id)))
        }
        id
    }

    suspend fun updateLoan(loan: Loan) = dao.updateLoan(loan)

    suspend fun deleteLoanWithHistory(loan: Loan) = runAtomic {
        val payments = dao.getAllLoanPaymentsSnapshot().filter { it.loanId == loan.id }
        for (payment in payments) {
            reverseActiveJournal("LOAN_PAYMENT", payment.id, "Parent loan deleted")
        }
        reverseActiveJournal("LOAN", loan.id, "Loan deleted")
        dao.deletePaymentsForLoan(loan.id)
        dao.deleteLoan(loan)
        enqueueOutbox("LOAN", loan.id, "DELETE", "DELETE")
    }

    suspend fun deleteLoan(loan: Loan) = deleteLoanWithHistory(loan)

    // Loan payment / collection with strict poysha validation (never counts as Income/Expense)
    suspend fun recordLoanPayment(
        loan: Loan,
        paymentAmount: Double,
        accountId: Long,
        date: Long,
        note: String
    ): TransactionOperationResult {
        val paymentPoysha = Money.toPoysha(paymentAmount)
        if (paymentPoysha <= 0L) {
            return TransactionOperationResult.Error("Payment amount must be greater than zero")
        }
        if (date <= 0L) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        return runAtomic {
            val freshLoan = dao.getLoanById(loan.id) ?: loan
            val principalPoysha = Money.toPoysha(freshLoan.principalAmount)
            val alreadyPaidPoysha = Money.toPoysha(freshLoan.paidAmount)
            val remainingPoysha = (principalPoysha - alreadyPaidPoysha).coerceAtLeast(0L)

            if (paymentPoysha > remainingPoysha) {
                return@runAtomic TransactionOperationResult.Error(
                    "Payment amount cannot exceed outstanding principal (${Money.formatPoysha(remainingPoysha)})"
                )
            }
            if (freshLoan.type == LoanType.BORROWED) {
                val availablePoysha = calculateAccountBalancePoysha(accountId)
                if (paymentPoysha > availablePoysha) {
                    val account = dao.getAccountById(accountId)
                    return@runAtomic TransactionOperationResult.InsufficientFunds(
                        accountName = account?.name ?: "Account",
                        availableBalance = Money.fromPoysha(availablePoysha),
                        requestedAmount = Money.fromPoysha(paymentPoysha)
                    )
                }
            }

            val payment = LoanPayment(
                loanId = freshLoan.id,
                amount = Money.fromPoysha(paymentPoysha),
                accountId = accountId,
                date = date,
                note = note
            )
            val paymentId = dao.insertLoanPayment(payment)
            postJournal(LedgerEngine.draftForLoanPayment(freshLoan, payment.copy(id = paymentId)))

            val updatedPaidPoysha = Money.add(alreadyPaidPoysha, paymentPoysha)
            val newStatus = if (updatedPaidPoysha >= principalPoysha) LoanStatus.SETTLED else LoanStatus.ACTIVE
            dao.updateLoan(
                freshLoan.copy(
                    paidAmount = Money.fromPoysha(updatedPaidPoysha),
                    status = newStatus
                )
            )
            enqueueOutbox("LOAN_PAYMENT", paymentId, "UPSERT", "PAYMENT $paymentPoysha")
            TransactionOperationResult.Success(freshLoan.id)
        }
    }

    // Budgets
    suspend fun insertBudget(budget: Budget): Long = dao.insertBudget(budget)
    suspend fun updateBudget(budget: Budget) = dao.updateBudget(budget)
    suspend fun deleteBudget(budget: Budget) = dao.deleteBudget(budget)

    // Savings Goals
    suspend fun insertSavingsGoal(goal: SavingsGoal): Long = dao.insertSavingsGoal(goal)
    suspend fun updateSavingsGoal(goal: SavingsGoal) = dao.updateSavingsGoal(goal)
    suspend fun deleteSavingsGoal(goal: SavingsGoal) = dao.deleteSavingsGoal(goal)

    suspend fun adjustSavingsGoal(goal: SavingsGoal, deltaAmount: Double) {
        val currentPoysha = Money.toPoysha(goal.currentAmount)
        val deltaPoysha = Money.toPoysha(deltaAmount)
        val targetPoysha = Money.toPoysha(goal.targetAmount)
        val newPoysha = Money.add(currentPoysha, deltaPoysha).coerceAtLeast(0L)
        dao.updateSavingsGoal(
            goal.copy(
                currentAmount = Money.fromPoysha(newPoysha),
                isCompleted = newPoysha >= targetPoysha
            )
        )
    }

    // Recurring Bills & EMI Reminders
    suspend fun insertRecurringBill(bill: RecurringBill): Long = dao.insertRecurringBill(bill)
    suspend fun updateRecurringBill(bill: RecurringBill) = dao.updateRecurringBill(bill)
    suspend fun deleteRecurringBill(bill: RecurringBill) = dao.deleteRecurringBill(bill)

    // Auto-Sync Pending Transactions (Review Inbox First)
    suspend fun getPendingByDedupKey(dedupKey: String): PendingTransaction? =
        dao.getPendingByDedupKey(dedupKey)

    suspend fun insertPendingTransaction(pending: PendingTransaction): Long =
        dao.insertPendingTransaction(pending)

    suspend fun updatePendingTransaction(pending: PendingTransaction) =
        dao.updatePendingTransaction(pending)

    suspend fun dismissPendingTransaction(pending: PendingTransaction) {
        dao.updatePendingTransaction(pending.copy(status = PendingTxStatus.DISMISSED))
    }

    suspend fun clearProcessedPendingTransactions() =
        dao.clearProcessedPendingTransactions()

    suspend fun getPendingTransactionsSnapshot(): List<PendingTransaction> =
        dao.getPendingTransactionsSnapshot()

    suspend fun approvePendingTransaction(
        pending: PendingTransaction,
        accountId: Long,
        categoryId: Long?,
        toAccountId: Long? = null,
        markAsAutoPosted: Boolean = false,
        bypassBalanceCheck: Boolean = false,
        recordFeeSeparately: Boolean = false,
        feeCategoryId: Long? = null
    ): TransactionOperationResult = runAtomic {
        val result = when (pending.type) {
            TransactionType.INCOME -> recordIncome(
                amount = pending.amount,
                accountId = accountId,
                categoryId = categoryId,
                date = pending.detectedAt,
                note = pending.note
            )
            TransactionType.EXPENSE -> {
                if (bypassBalanceCheck) {
                    val amountPoysha = Money.toPoysha(pending.amount)
                    val tx = Transaction(
                        type = TransactionType.EXPENSE,
                        amount = Money.fromPoysha(amountPoysha),
                        accountId = accountId,
                        categoryId = categoryId,
                        date = pending.detectedAt,
                        note = pending.note
                    )
                    val id = dao.insertTransaction(tx)
                    postJournal(LedgerEngine.draftForTransaction(tx.copy(id = id)))
                    TransactionOperationResult.Success(id)
                } else {
                    recordExpense(
                        amount = pending.amount,
                        accountId = accountId,
                        categoryId = categoryId,
                        date = pending.detectedAt,
                        note = pending.note
                    )
                }
            }
            TransactionType.TRANSFER -> {
                val destId = toAccountId ?: pending.matchedToAccountId
                if (destId == null || destId == accountId) {
                    TransactionOperationResult.Error("Please select a valid destination wallet for transfer")
                } else if (bypassBalanceCheck) {
                    val amountPoysha = Money.toPoysha(pending.amount)
                    val tx = Transaction(
                        type = TransactionType.TRANSFER,
                        amount = Money.fromPoysha(amountPoysha),
                        accountId = accountId,
                        toAccountId = destId,
                        categoryId = null,
                        date = pending.detectedAt,
                        note = pending.note
                    )
                    val id = dao.insertTransaction(tx)
                    postJournal(LedgerEngine.draftForTransaction(tx.copy(id = id)))
                    TransactionOperationResult.Success(id)
                } else {
                    executeTransfer(
                        fromAccountId = accountId,
                        toAccountId = destId,
                        amount = pending.amount,
                        date = pending.detectedAt,
                        note = pending.note
                    )
                }
            }
        }

        if (result is TransactionOperationResult.Success) {
            var feeTxId: Long? = null
            val feePoysha = Money.toPoysha(pending.fee)
            if (recordFeeSeparately && feePoysha > 0L) {
                val feeTx = Transaction(
                    type = TransactionType.EXPENSE,
                    amount = Money.fromPoysha(feePoysha),
                    accountId = accountId,
                    categoryId = feeCategoryId,
                    date = pending.detectedAt,
                    note = "${pending.sourceApp} Fee / Charge" +
                        if (pending.trxId.isNotBlank()) " • TrxID: ${pending.trxId}" else ""
                )
                feeTxId = dao.insertTransaction(feeTx)
                postJournal(LedgerEngine.draftForTransaction(feeTx.copy(id = feeTxId)))
            }
            dao.updatePendingTransaction(
                pending.copy(
                    matchedAccountId = accountId,
                    matchedToAccountId = toAccountId ?: pending.matchedToAccountId,
                    suggestedCategoryId = categoryId,
                    status = if (markAsAutoPosted) PendingTxStatus.AUTO_POSTED else PendingTxStatus.APPROVED,
                    postedTransactionId = result.id,
                    feeTransactionId = feeTxId
                )
            )
        }
        result
    }

    suspend fun undoPostedPendingTransaction(pending: PendingTransaction): Boolean = runAtomic {
        val postedId = pending.postedTransactionId ?: return@runAtomic false
        deleteTransactionById(postedId, reason = "Undo approved auto-sync entry")
        pending.feeTransactionId?.let { deleteTransactionById(it, reason = "Undo auto-sync fee") }
        dao.updatePendingTransaction(
            pending.copy(
                status = PendingTxStatus.PENDING,
                postedTransactionId = null,
                feeTransactionId = null
            )
        )
        true
    }

    suspend fun pairAsTransfer(
        outgoing: PendingTransaction,
        incoming: PendingTransaction
    ): PendingTransaction = runAtomic {
        val combinedNote = "${outgoing.sourceApp} → ${incoming.sourceApp} Transfer" +
            (listOf(outgoing.trxId, incoming.trxId).filter { it.isNotBlank() }.distinct()
                .takeIf { it.isNotEmpty() }?.joinToString("/").let { if (it != null) " • TrxID: $it" else "" })
        val mergedFeePoysha = Money.add(Money.toPoysha(outgoing.fee), Money.toPoysha(incoming.fee))
        val merged = outgoing.copy(
            sourceApp = "${outgoing.sourceApp} → ${incoming.sourceApp}",
            type = TransactionType.TRANSFER,
            matchedToAccountId = incoming.matchedAccountId,
            suggestedCategoryId = null,
            note = combinedNote,
            confidence = maxOf(outgoing.confidence, incoming.confidence).coerceAtLeast(90),
            fee = Money.fromPoysha(mergedFeePoysha)
        )
        dao.updatePendingTransaction(merged)
        dao.updatePendingTransaction(incoming.copy(status = PendingTxStatus.DISMISSED))
        merged
    }

    suspend fun reconcileBalanceAndApprove(
        pending: PendingTransaction,
        accountId: Long,
        categoryId: Long?,
        recordFeeSeparately: Boolean = false,
        feeCategoryId: Long? = null
    ): TransactionOperationResult = runAtomic {
        val reported = pending.reportedBalance
            ?: return@runAtomic approvePendingTransaction(
                pending = pending,
                accountId = accountId,
                categoryId = categoryId,
                bypassBalanceCheck = true,
                recordFeeSeparately = recordFeeSeparately,
                feeCategoryId = feeCategoryId
            )
        val account = dao.getAccountById(accountId)
            ?: return@runAtomic TransactionOperationResult.Error("Account not found")

        val approveResult = approvePendingTransaction(
            pending = pending,
            accountId = accountId,
            categoryId = categoryId,
            bypassBalanceCheck = true,
            recordFeeSeparately = recordFeeSeparately,
            feeCategoryId = feeCategoryId
        )
        if (approveResult is TransactionOperationResult.Success) {
            val currentCalcPoysha = calculateAccountBalancePoysha(accountId)
            val reportedPoysha = Money.toPoysha(reported)
            val diffPoysha = Money.subtract(reportedPoysha, currentCalcPoysha)
            if (diffPoysha != 0L) {
                val updatedInitPoysha = Money.add(Money.toPoysha(account.initialBalance), diffPoysha)
                dao.updateAccount(account.copy(initialBalance = Money.fromPoysha(updatedInitPoysha)))
            }
        }
        approveResult
    }

    // ---- Backup & Restore Snapshot ----

    suspend fun createBackupSnapshot(): FinanceBackupSnapshot = FinanceBackupSnapshot(
        formatVersion = 1,
        createdAt = System.currentTimeMillis(),
        accounts = dao.getAllAccountsSnapshot(),
        categories = dao.getAllCategoriesSnapshot(),
        subCategories = ledgerDao?.getAllSubCategoriesSnapshot() ?: emptyList(),
        transactions = dao.getAllTransactionsSnapshot(),
        loans = dao.getAllLoansSnapshot(),
        loanPayments = dao.getAllLoanPaymentsSnapshot(),
        budgets = dao.getAllBudgetsSnapshot(),
        savingsGoals = dao.getAllSavingsGoalsSnapshot(),
        pendingTransactions = dao.getAllPendingTransactionsSnapshot(),
        journalEntries = ledgerDao?.getAllJournalEntriesSnapshot() ?: emptyList(),
        journalLines = ledgerDao?.getAllJournalLinesSnapshot() ?: emptyList(),
        transactionRevisions = ledgerDao?.getAllRevisionsSnapshot() ?: emptyList(),
        invoices = dao.getAllInvoicesSnapshot(),
        p2pRequests = dao.getAllP2pRequestsSnapshot()
    )

    suspend fun restoreFromBackupSnapshot(snapshot: FinanceBackupSnapshot) = runAtomic {
        ledgerDao?.deleteAllJournalLines()
        ledgerDao?.deleteAllJournalEntries()
        ledgerDao?.deleteAllRevisions()
        ledgerDao?.deleteAllSubCategories()
        ledgerDao?.deleteAllOutboxItems()

        dao.deleteAllP2pRequests()
        dao.deleteAllInvoices()
        dao.deleteAllPendingTransactions()
        dao.deleteAllSavingsGoals()
        dao.deleteAllBudgets()
        dao.deleteAllLoanPayments()
        dao.deleteAllLoans()
        dao.deleteAllTransactions()
        dao.deleteAllCategories()
        dao.deleteAllAccounts()

        if (snapshot.accounts.isNotEmpty()) dao.insertAccounts(snapshot.accounts)
        if (snapshot.categories.isNotEmpty()) dao.insertCategories(snapshot.categories)
        if (snapshot.subCategories.isNotEmpty()) ledgerDao?.insertSubCategories(snapshot.subCategories)
        if (snapshot.transactions.isNotEmpty()) dao.insertTransactions(snapshot.transactions)
        if (snapshot.loans.isNotEmpty()) dao.insertLoans(snapshot.loans)
        if (snapshot.loanPayments.isNotEmpty()) dao.insertLoanPayments(snapshot.loanPayments)
        if (snapshot.budgets.isNotEmpty()) dao.insertBudgets(snapshot.budgets)
        if (snapshot.savingsGoals.isNotEmpty()) dao.insertSavingsGoals(snapshot.savingsGoals)
        if (snapshot.pendingTransactions.isNotEmpty()) dao.insertPendingTransactions(snapshot.pendingTransactions)
        if (snapshot.journalEntries.isNotEmpty()) ledgerDao?.insertJournalEntries(snapshot.journalEntries)
        if (snapshot.journalLines.isNotEmpty()) ledgerDao?.insertJournalLines(snapshot.journalLines)
        if (snapshot.transactionRevisions.isNotEmpty()) ledgerDao?.insertRevisions(snapshot.transactionRevisions)
        if (snapshot.invoices.isNotEmpty()) dao.insertInvoices(snapshot.invoices)
        if (snapshot.p2pRequests.isNotEmpty()) dao.insertP2pRequests(snapshot.p2pRequests)
    }

    // ---- Persistent Invoices ----

    fun buildInvoiceNumber(transactionId: Long, dateMillis: Long): String {
        val datePart = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
            .format(java.util.Date(if (dateMillis > 0L) dateMillis else System.currentTimeMillis()))
        return "INV-$datePart-${String.format(java.util.Locale.US, "%04d", transactionId)}"
    }

    suspend fun persistInvoiceForTransaction(
        tx: Transaction,
        pdfFilePath: String? = null,
        status: String = "SETTLED"
    ): InvoiceRecord {
        val existing = dao.getInvoiceByTransactionId(tx.id)
        val accountName = dao.getAccountById(tx.accountId)?.name.orEmpty()
        val toAccountName = tx.toAccountId?.let { dao.getAccountById(it)?.name.orEmpty() }.orEmpty()
        val categoryName = tx.categoryId?.let { catId ->
            dao.getAllCategoriesSnapshot().firstOrNull { it.id == catId }?.name.orEmpty()
        }.orEmpty()
        val invNum = existing?.invoiceNumber ?: buildInvoiceNumber(tx.id, tx.date)
        val record = InvoiceRecord(
            id = existing?.id ?: 0L,
            invoiceNumber = invNum,
            transactionId = tx.id,
            type = tx.type.name,
            amountPoysha = Money.toPoysha(tx.amount),
            date = tx.date,
            categoryName = categoryName,
            accountName = accountName,
            toAccountName = toAccountName,
            note = tx.note,
            pdfFilePath = pdfFilePath ?: existing?.pdfFilePath,
            status = status,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        val id = dao.insertInvoice(record)
        enqueueOutbox("INVOICE", id, "UPSERT", invNum)
        return record.copy(id = id)
    }

    // ---- P2P Receive / Request Money (UID or QR) with Balance-Checked Accept ----

    suspend fun createP2pPaymentRequest(
        requesterUserId: String,
        requesterName: String,
        payerUserId: String,
        amount: Double,
        note: String = "",
        requesterAccountId: Long? = null
    ): P2pPaymentRequest? {
        val amountPoysha = Money.toPoysha(amount)
        if (amountPoysha <= 0L) return null
        val cleanRequester = requesterUserId.trim()
        if (cleanRequester.isEmpty()) return null
        val cleanPayer = payerUserId.trim()
        val requestId = "REQ-${java.util.UUID.randomUUID().toString().take(8).uppercase(java.util.Locale.US)}"
        val qrPayload = P2pQrHelper.buildPayload(
            requestId = requestId,
            requesterUserId = cleanRequester,
            requesterName = requesterName.ifBlank { cleanRequester },
            payerUserId = cleanPayer,
            amountPoysha = amountPoysha,
            note = note
        )
        val request = P2pPaymentRequest(
            requestId = requestId,
            requesterUserId = cleanRequester,
            requesterName = requesterName.ifBlank { cleanRequester },
            payerUserId = cleanPayer,
            amountPoysha = amountPoysha,
            note = note.trim(),
            qrPayload = qrPayload,
            status = P2pPaymentRequest.STATUS_PENDING,
            requesterAccountId = requesterAccountId
        )
        return runAtomic {
            val id = dao.insertP2pRequest(request)
            enqueueOutbox("P2P_REQUEST", id, "UPSERT", "$requestId $amountPoysha")
            request.copy(id = id)
        }
    }

    suspend fun importOrSaveQrPaymentRequest(rawPayload: String): P2pPaymentRequest? {
        val parsed = P2pQrHelper.parsePayload(rawPayload) ?: return null
        val existing = dao.getP2pRequestById(parsed.requestId)
        if (existing != null) return existing
        val request = P2pPaymentRequest(
            requestId = parsed.requestId,
            requesterUserId = parsed.requesterUserId,
            requesterName = parsed.requesterName,
            payerUserId = parsed.payerUserId,
            amountPoysha = parsed.amountPoysha,
            note = parsed.note,
            qrPayload = rawPayload.trim(),
            status = P2pPaymentRequest.STATUS_PENDING
        )
        return runAtomic {
            val id = dao.insertP2pRequest(request)
            request.copy(id = id)
        }
    }

    suspend fun acceptP2pPaymentRequest(
        requestId: String,
        payerAccountId: Long,
        payerUserId: String,
        payerName: String,
        note: String = ""
    ): TransactionOperationResult = runAtomic {
        val req = dao.getP2pRequestById(requestId)
            ?: return@runAtomic TransactionOperationResult.Error("Payment request not found")
        if (req.status != P2pPaymentRequest.STATUS_PENDING) {
            return@runAtomic TransactionOperationResult.Error("This request is already ${req.status.lowercase()}")
        }
        val payerAccount = dao.getAccountById(payerAccountId)
            ?: return@runAtomic TransactionOperationResult.Error("Selected wallet not found")

        // Strict balance verification in integer poysha BEFORE moving any money
        val availablePoysha = calculateAccountBalancePoysha(payerAccountId)
        if (req.amountPoysha > availablePoysha) {
            dao.updateP2pRequest(
                req.copy(
                    failureReason = "Insufficient balance in ${payerAccount.name}"
                )
            )
            return@runAtomic TransactionOperationResult.InsufficientFunds(
                accountName = payerAccount.name,
                availableBalance = Money.fromPoysha(availablePoysha),
                requestedAmount = Money.fromPoysha(req.amountPoysha)
            )
        }

        val amount = Money.fromPoysha(req.amountPoysha)
        val combinedNote = buildString {
            append("[P2P ${req.requestId} -> ${req.requesterUserId}]")
            val memo = note.trim().ifBlank { req.note }
            if (memo.isNotBlank()) append(" • ").append(memo)
        }
        val now = System.currentTimeMillis()
        val reqWalletId = req.requesterAccountId
        val canTransferLocally = reqWalletId != null &&
            reqWalletId != payerAccountId &&
            dao.getAccountById(reqWalletId) != null

        val settledTx = if (canTransferLocally) {
            Transaction(
                type = TransactionType.TRANSFER,
                amount = amount,
                accountId = payerAccountId,
                toAccountId = reqWalletId,
                date = now,
                note = combinedNote
            )
        } else {
            Transaction(
                type = TransactionType.EXPENSE,
                amount = amount,
                accountId = payerAccountId,
                categoryId = null,
                date = now,
                note = combinedNote
            )
        }
        val txId = dao.insertTransaction(settledTx)
        val savedTx = settledTx.copy(id = txId)
        postJournal(LedgerEngine.draftForTransaction(savedTx))
        val invoice = persistInvoiceForTransaction(savedTx)

        dao.updateP2pRequest(
            req.copy(
                payerUserId = payerUserId.ifBlank { req.payerUserId },
                payerName = payerName.ifBlank { req.payerName },
                payerAccountId = payerAccountId,
                settledTransactionId = txId,
                invoiceNumber = invoice.invoiceNumber,
                failureReason = null,
                status = P2pPaymentRequest.STATUS_ACCEPTED,
                resolvedAt = now
            )
        )
        enqueueOutbox("TRANSACTION", txId, "UPSERT", "P2P_SETTLE ${req.requestId}")
        enqueueOutbox("P2P_REQUEST", req.id, "UPSERT", "ACCEPTED ${req.requestId}")
        TransactionOperationResult.Success(txId)
    }

    suspend fun declineP2pPaymentRequest(
        requestId: String,
        reason: String = "Declined by payer"
    ): Boolean = runAtomic {
        val req = dao.getP2pRequestById(requestId) ?: return@runAtomic false
        if (req.status != P2pPaymentRequest.STATUS_PENDING) return@runAtomic false
        dao.updateP2pRequest(
            req.copy(
                status = P2pPaymentRequest.STATUS_DECLINED,
                failureReason = reason.trim().ifBlank { "Declined by payer" },
                resolvedAt = System.currentTimeMillis()
            )
        )
        enqueueOutbox("P2P_REQUEST", req.id, "UPSERT", "DECLINED $requestId")
        true
    }

    suspend fun updateInvoicePdfPath(invoiceNumber: String, pdfPath: String) {
        if (invoiceNumber.isBlank() || pdfPath.isBlank()) return
        runAtomic {
            dao.updateInvoicePdfPath(invoiceNumber = invoiceNumber, pdfPath = pdfPath)
        }
    }
}
