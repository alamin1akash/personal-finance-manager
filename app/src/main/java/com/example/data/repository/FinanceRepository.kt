package com.example.data.repository

import com.example.data.dao.FinanceDao
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.Loan
import com.example.data.model.LoanPayment
import com.example.data.model.LoanStatus
import com.example.data.model.LoanType
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.SavingsGoal
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

sealed interface TransactionOperationResult {
    data class Success(val id: Long) : TransactionOperationResult
    data class InsufficientFunds(
        val accountName: String,
        val availableBalance: Double,
        val requestedAmount: Double
    ) : TransactionOperationResult
    data class Error(val message: String) : TransactionOperationResult
}

class FinanceRepository(private val dao: FinanceDao) {

    val allAccounts: Flow<List<Account>> = dao.getAllAccounts()
    val allCategories: Flow<List<Category>> = dao.getAllCategories()
    val allTransactions: Flow<List<Transaction>> = dao.getAllTransactions()
    val allLoans: Flow<List<Loan>> = dao.getAllLoans()
    val allLoanPayments: Flow<List<LoanPayment>> = dao.getAllLoanPayments()
    val allBudgets: Flow<List<Budget>> = dao.getAllBudgets()
    val allSavingsGoals: Flow<List<SavingsGoal>> = dao.getAllSavingsGoals()
    val pendingTransactions: Flow<List<PendingTransaction>> = dao.getPendingTransactions()
    val allPendingTransactions: Flow<List<PendingTransaction>> = dao.getAllPendingTransactions()
    val pendingCount: Flow<Int> = dao.getPendingCount()

    fun getRecentTransactions(limit: Int): Flow<List<Transaction>> =
        dao.getRecentTransactions(limit)

    fun getCategoriesByType(type: CategoryType): Flow<List<Category>> =
        dao.getCategoriesByType(type)

    fun getBudgetsForMonth(monthYear: String): Flow<List<Budget>> =
        dao.getBudgetsForMonth(monthYear)

    fun getPaymentsForLoan(loanId: Long): Flow<List<LoanPayment>> =
        dao.getPaymentsForLoan(loanId)

    // Calculate live available balance for a specific account
    suspend fun calculateAccountBalance(accountId: Long, excludeTransactionId: Long? = null): Double {
        val account = dao.getAccountById(accountId) ?: return 0.0
        var balance = account.initialBalance

        val transactions = dao.getAllTransactionsSnapshot()
        for (tx in transactions) {
            if (excludeTransactionId != null && tx.id == excludeTransactionId) continue
            when (tx.type) {
                TransactionType.INCOME -> {
                    if (tx.accountId == accountId) balance += tx.amount
                }
                TransactionType.EXPENSE -> {
                    if (tx.accountId == accountId) balance -= tx.amount
                }
                TransactionType.TRANSFER -> {
                    if (tx.accountId == accountId) balance -= tx.amount
                    if (tx.toAccountId == accountId) balance += tx.amount
                }
            }
        }

        val loans = dao.getAllLoansSnapshot()
        val loanMap = loans.associateBy { it.id }
        for (loan in loans) {
            if (loan.accountId == accountId) {
                if (loan.type == LoanType.LENT) {
                    balance -= loan.principalAmount
                } else {
                    balance += loan.principalAmount
                }
            }
        }

        val payments = dao.getAllLoanPaymentsSnapshot()
        for (pmt in payments) {
            val loan = loanMap[pmt.loanId]
            if (pmt.accountId == accountId && loan != null) {
                if (loan.type == LoanType.LENT) {
                    balance += pmt.amount
                } else {
                    balance -= pmt.amount
                }
            }
        }

        return balance
    }

    // Accounts
    suspend fun insertAccount(account: Account): Long = dao.insertAccount(account)
    suspend fun updateAccount(account: Account) = dao.updateAccount(account)
    suspend fun deleteAccount(account: Account) = dao.deleteAccount(account)

    // Categories
    suspend fun insertCategory(category: Category): Long = dao.insertCategory(category)
    suspend fun updateCategory(category: Category) = dao.updateCategory(category)
    suspend fun deleteCategory(category: Category) = dao.deleteCategory(category)

    // Record Income with validation
    suspend fun recordIncome(
        amount: Double,
        accountId: Long,
        categoryId: Long?,
        date: Long,
        note: String
    ): TransactionOperationResult {
        if (amount <= 0) {
            return TransactionOperationResult.Error("Amount must be greater than zero")
        }
        if (date <= 0) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        val tx = Transaction(
            type = TransactionType.INCOME,
            amount = amount,
            accountId = accountId,
            categoryId = categoryId,
            date = date,
            note = note
        )
        val id = dao.insertTransaction(tx)
        return TransactionOperationResult.Success(id)
    }

    // Record Expense with STRICT balance check: blocks if insufficient balance
    suspend fun recordExpense(
        amount: Double,
        accountId: Long,
        categoryId: Long?,
        date: Long,
        note: String
    ): TransactionOperationResult {
        if (amount <= 0) {
            return TransactionOperationResult.Error("Amount must be greater than zero")
        }
        if (date <= 0) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        val available = calculateAccountBalance(accountId)
        if (amount > available + 0.0001) {
            val account = dao.getAccountById(accountId)
            return TransactionOperationResult.InsufficientFunds(
                accountName = account?.name ?: "Account",
                availableBalance = available,
                requestedAmount = amount
            )
        }
        val tx = Transaction(
            type = TransactionType.EXPENSE,
            amount = amount,
            accountId = accountId,
            categoryId = categoryId,
            date = date,
            note = note
        )
        val id = dao.insertTransaction(tx)
        return TransactionOperationResult.Success(id)
    }

    // Transfer between accounts with STRICT source balance check
    suspend fun executeTransfer(
        fromAccountId: Long,
        toAccountId: Long,
        amount: Double,
        date: Long,
        note: String
    ): TransactionOperationResult {
        if (amount <= 0) {
            return TransactionOperationResult.Error("Amount must be greater than zero")
        }
        if (date <= 0) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        if (fromAccountId == toAccountId) {
            return TransactionOperationResult.Error("Source and destination accounts must be different")
        }
        val available = calculateAccountBalance(fromAccountId)
        if (amount > available + 0.0001) {
            val account = dao.getAccountById(fromAccountId)
            return TransactionOperationResult.InsufficientFunds(
                accountName = account?.name ?: "Source Account",
                availableBalance = available,
                requestedAmount = amount
            )
        }
        val transferTx = Transaction(
            type = TransactionType.TRANSFER,
            amount = amount,
            accountId = fromAccountId,
            toAccountId = toAccountId,
            date = date,
            note = note.ifBlank { "Account Transfer" }
        )
        val id = dao.insertTransaction(transferTx)
        return TransactionOperationResult.Success(id)
    }

    suspend fun insertTransaction(transaction: Transaction): Long {
        require(transaction.date > 0) { "Transaction date is mandatory" }
        return dao.insertTransaction(transaction)
    }

    suspend fun updateTransactionWithValidation(
        updatedTx: Transaction
    ): TransactionOperationResult {
        if (updatedTx.date <= 0) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        if (updatedTx.type == TransactionType.EXPENSE || updatedTx.type == TransactionType.TRANSFER) {
            val available = calculateAccountBalance(updatedTx.accountId, excludeTransactionId = updatedTx.id)
            if (updatedTx.amount > available + 0.0001) {
                val account = dao.getAccountById(updatedTx.accountId)
                return TransactionOperationResult.InsufficientFunds(
                    accountName = account?.name ?: "Account",
                    availableBalance = available,
                    requestedAmount = updatedTx.amount
                )
            }
        }
        dao.updateTransaction(updatedTx)
        return TransactionOperationResult.Success(updatedTx.id)
    }

    suspend fun deleteTransaction(transaction: Transaction) = dao.deleteTransaction(transaction)
    suspend fun deleteTransactionById(id: Long) = dao.deleteTransactionById(id)

    // Loans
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
        if (principalAmount <= 0) {
            return TransactionOperationResult.Error("Principal amount must be greater than zero")
        }
        if (date <= 0) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        // If money is being lent, it leaves accountId -> check available balance!
        if (type == LoanType.LENT) {
            val available = calculateAccountBalance(accountId)
            if (principalAmount > available + 0.0001) {
                val account = dao.getAccountById(accountId)
                return TransactionOperationResult.InsufficientFunds(
                    accountName = account?.name ?: "Account",
                    availableBalance = available,
                    requestedAmount = principalAmount
                )
            }
        }
        val loan = Loan(
            personName = personName,
            phone = phone,
            type = type,
            principalAmount = principalAmount,
            paidAmount = 0.0,
            accountId = accountId,
            dueDate = dueDate,
            note = note,
            date = date
        )
        val id = dao.insertLoan(loan)
        return TransactionOperationResult.Success(id)
    }

    suspend fun insertLoan(loan: Loan): Long {
        require(loan.date > 0) { "Loan date is mandatory" }
        return dao.insertLoan(loan)
    }
    suspend fun updateLoan(loan: Loan) = dao.updateLoan(loan)

    suspend fun deleteLoanWithHistory(loan: Loan) {
        dao.deletePaymentsForLoan(loan.id)
        dao.deleteLoan(loan)
    }

    suspend fun deleteLoan(loan: Loan) = deleteLoanWithHistory(loan)

    // Record loan payment / collection with strict validation
    suspend fun recordLoanPayment(
        loan: Loan,
        paymentAmount: Double,
        accountId: Long,
        date: Long,
        note: String
    ): TransactionOperationResult {
        if (paymentAmount <= 0) {
            return TransactionOperationResult.Error("Payment amount must be greater than zero")
        }
        if (date <= 0) {
            return TransactionOperationResult.Error("Transaction date is mandatory")
        }
        if (paymentAmount > loan.remainingAmount + 0.0001) {
            return TransactionOperationResult.Error("Payment amount cannot exceed outstanding principal (${loan.remainingAmount})")
        }
        // If repaying borrowed money, cash leaves accountId -> check available balance!
        if (loan.type == LoanType.BORROWED) {
            val available = calculateAccountBalance(accountId)
            if (paymentAmount > available + 0.0001) {
                val account = dao.getAccountById(accountId)
                return TransactionOperationResult.InsufficientFunds(
                    accountName = account?.name ?: "Account",
                    availableBalance = available,
                    requestedAmount = paymentAmount
                )
            }
        }

        val payment = LoanPayment(
            loanId = loan.id,
            amount = paymentAmount,
            accountId = accountId,
            date = date,
            note = note
        )
        dao.insertLoanPayment(payment)

        val updatedPaid = loan.paidAmount + paymentAmount
        val newStatus = if (updatedPaid >= loan.principalAmount - 0.0001) LoanStatus.SETTLED else LoanStatus.ACTIVE
        val updatedLoan = loan.copy(
            paidAmount = updatedPaid,
            status = newStatus
        )
        dao.updateLoan(updatedLoan)
        return TransactionOperationResult.Success(loan.id)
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
        val newAmount = (goal.currentAmount + deltaAmount).coerceAtLeast(0.0)
        val isCompleted = newAmount >= goal.targetAmount
        dao.updateSavingsGoal(
            goal.copy(
                currentAmount = newAmount,
                isCompleted = isCompleted
            )
        )
    }

    // Auto-Sync Pending Transactions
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

    suspend fun approvePendingTransaction(
        pending: PendingTransaction,
        accountId: Long,
        categoryId: Long?,
        toAccountId: Long? = null,
        markAsAutoPosted: Boolean = false,
        bypassBalanceCheck: Boolean = false
    ): TransactionOperationResult {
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
                    val tx = Transaction(
                        type = TransactionType.EXPENSE,
                        amount = pending.amount,
                        accountId = accountId,
                        categoryId = categoryId,
                        date = pending.detectedAt,
                        note = pending.note
                    )
                    TransactionOperationResult.Success(dao.insertTransaction(tx))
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
                    val tx = Transaction(
                        type = TransactionType.TRANSFER,
                        amount = pending.amount,
                        accountId = accountId,
                        toAccountId = destId,
                        categoryId = null,
                        date = pending.detectedAt,
                        note = pending.note
                    )
                    TransactionOperationResult.Success(dao.insertTransaction(tx))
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
            // Also record fee as a separate expense note only if user wants? Keep atomic & clean: fee is already in note.
            dao.updatePendingTransaction(
                pending.copy(
                    matchedAccountId = accountId,
                    matchedToAccountId = toAccountId ?: pending.matchedToAccountId,
                    suggestedCategoryId = categoryId,
                    status = if (markAsAutoPosted) PendingTxStatus.AUTO_POSTED else PendingTxStatus.APPROVED
                )
            )
        }
        return result
    }

    /**
     * Adjusts an account's opening balance so that after approving a bank SMS transaction,
     * the wallet balance matches the exact bank-reported balance.
     */
    suspend fun reconcileBalanceAndApprove(
        pending: PendingTransaction,
        accountId: Long,
        categoryId: Long?
    ): TransactionOperationResult {
        val reported = pending.reportedBalance
            ?: return approvePendingTransaction(pending, accountId, categoryId, bypassBalanceCheck = true)
        val account = dao.getAccountById(accountId)
            ?: return TransactionOperationResult.Error("Account not found")

        val approveResult = approvePendingTransaction(
            pending = pending,
            accountId = accountId,
            categoryId = categoryId,
            bypassBalanceCheck = true
        )
        if (approveResult is TransactionOperationResult.Success) {
            val currentCalc = calculateAccountBalance(accountId)
            val diff = reported - currentCalc
            if (kotlin.math.abs(diff) > 0.005) {
                dao.updateAccount(account.copy(initialBalance = account.initialBalance + diff))
            }
        }
        return approveResult
    }
}
