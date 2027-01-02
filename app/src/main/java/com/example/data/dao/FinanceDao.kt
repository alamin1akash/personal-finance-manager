package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.Loan
import com.example.data.model.LoanPayment
import com.example.data.model.RecurringBill
import com.example.data.model.SavingsGoal
import com.example.data.model.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    // Accounts
    @Query("SELECT * FROM accounts WHERE isArchived = 0 ORDER BY id ASC")
    fun getAllAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE isArchived = 1 ORDER BY id ASC")
    fun getArchivedAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: Long): Account?

    @Query("SELECT * FROM accounts WHERE id = :id")
    fun observeAccountById(id: Long): Flow<Account?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: Account): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<Account>)

    @Update
    suspend fun updateAccount(account: Account)

    @Delete
    suspend fun deleteAccount(account: Account)

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun getAccountCount(): Int

    // Categories
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY name ASC")
    fun getCategoriesByType(type: CategoryType): Flow<List<Category>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<Category>)

    @Update
    suspend fun updateCategory(category: Category)

    @Delete
    suspend fun deleteCategory(category: Category)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    @Query("SELECT * FROM categories ORDER BY name ASC")
    suspend fun getAllCategoriesSnapshot(): List<Category>

    // Transactions
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC LIMIT :limit")
    fun getRecentTransactions(limit: Int): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC, id DESC")
    fun getTransactionsBetween(startDate: Long, endDate: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId ORDER BY date DESC, id DESC")
    fun getTransactionsForAccount(accountId: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE categoryId = :categoryId ORDER BY date DESC, id DESC")
    fun getTransactionsForCategory(categoryId: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): Transaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    // Loans
    @Query("SELECT * FROM loans ORDER BY date DESC, id DESC")
    fun getAllLoans(): Flow<List<Loan>>

    @Query("SELECT * FROM loans WHERE id = :id")
    suspend fun getLoanById(id: Long): Loan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: Loan): Long

    @Update
    suspend fun updateLoan(loan: Loan)

    @Delete
    suspend fun deleteLoan(loan: Loan)

    // Loan Payments
    @Query("SELECT * FROM loan_payments WHERE loanId = :loanId ORDER BY date DESC, id DESC")
    fun getPaymentsForLoan(loanId: Long): Flow<List<LoanPayment>>

    @Query("SELECT * FROM loan_payments ORDER BY date DESC, id DESC")
    fun getAllLoanPayments(): Flow<List<LoanPayment>>

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactionsSnapshot(): List<Transaction>

    @Query("SELECT * FROM loans")
    suspend fun getAllLoansSnapshot(): List<Loan>

    @Query("SELECT * FROM loan_payments")
    suspend fun getAllLoanPaymentsSnapshot(): List<LoanPayment>

    @Query("SELECT * FROM accounts")
    suspend fun getAllAccountsSnapshot(): List<Account>

    @Query("DELETE FROM loan_payments WHERE loanId = :loanId")
    suspend fun deletePaymentsForLoan(loanId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanPayment(payment: LoanPayment): Long

    @Delete
    suspend fun deleteLoanPayment(payment: LoanPayment)

    // Budgets
    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear")
    fun getBudgetsForMonth(monthYear: String): Flow<List<Budget>>

    @Query("SELECT * FROM budgets")
    fun getAllBudgets(): Flow<List<Budget>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: Budget): Long

    @Update
    suspend fun updateBudget(budget: Budget)

    @Delete
    suspend fun deleteBudget(budget: Budget)

    // Savings Goals
    @Query("SELECT * FROM savings_goals ORDER BY isCompleted ASC, createdAt DESC")
    fun getAllSavingsGoals(): Flow<List<SavingsGoal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoal(goal: SavingsGoal): Long

    @Update
    suspend fun updateSavingsGoal(goal: SavingsGoal)

    @Delete
    suspend fun deleteSavingsGoal(goal: SavingsGoal)

    // Auto-Detected Pending Transactions (from Bank/MFS notifications & SMS)
    @Query("SELECT * FROM pending_transactions WHERE status = 'PENDING' ORDER BY detectedAt DESC, id DESC")
    fun getPendingTransactions(): Flow<List<com.example.data.model.PendingTransaction>>

    @Query("SELECT * FROM pending_transactions ORDER BY detectedAt DESC, id DESC LIMIT 100")
    fun getAllPendingTransactions(): Flow<List<com.example.data.model.PendingTransaction>>

    @Query("SELECT COUNT(*) FROM pending_transactions WHERE status = 'PENDING'")
    fun getPendingCount(): Flow<Int>

    @Query("SELECT * FROM pending_transactions WHERE id = :id")
    suspend fun getPendingById(id: Long): com.example.data.model.PendingTransaction?

    @Query("SELECT * FROM pending_transactions WHERE dedupKey = :dedupKey LIMIT 1")
    suspend fun getPendingByDedupKey(dedupKey: String): com.example.data.model.PendingTransaction?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPendingTransaction(pending: com.example.data.model.PendingTransaction): Long

    @Update
    suspend fun updatePendingTransaction(pending: com.example.data.model.PendingTransaction)

    @Delete
    suspend fun deletePendingTransaction(pending: com.example.data.model.PendingTransaction)

    @Query("SELECT * FROM pending_transactions WHERE status = 'PENDING' ORDER BY detectedAt DESC, id DESC")
    suspend fun getPendingTransactionsSnapshot(): List<com.example.data.model.PendingTransaction>

    @Query("SELECT * FROM pending_transactions ORDER BY detectedAt DESC, id DESC")
    suspend fun getAllPendingTransactionsSnapshot(): List<com.example.data.model.PendingTransaction>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgetsSnapshot(): List<Budget>

    @Query("SELECT * FROM savings_goals")
    suspend fun getAllSavingsGoalsSnapshot(): List<SavingsGoal>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<Transaction>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoans(loans: List<Loan>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanPayments(payments: List<LoanPayment>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgets(budgets: List<Budget>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoals(goals: List<SavingsGoal>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingTransactions(items: List<com.example.data.model.PendingTransaction>)

    @Query("DELETE FROM pending_transactions WHERE status != 'PENDING'")
    suspend fun clearProcessedPendingTransactions()

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM loan_payments")
    suspend fun deleteAllLoanPayments()

    @Query("DELETE FROM loans")
    suspend fun deleteAllLoans()

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAllSavingsGoals()

    @Query("DELETE FROM pending_transactions")
    suspend fun deleteAllPendingTransactions()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    // Recurring Bills & EMI Reminders
    @Query("SELECT * FROM recurring_bills ORDER BY isActive DESC, nextDueDateMillis ASC, id DESC")
    fun getAllRecurringBills(): Flow<List<RecurringBill>>

    @Query("SELECT * FROM recurring_bills WHERE isActive = 1 ORDER BY nextDueDateMillis ASC")
    suspend fun getActiveRecurringBillsSnapshot(): List<RecurringBill>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringBill(bill: RecurringBill): Long

    @Update
    suspend fun updateRecurringBill(bill: RecurringBill)

    @Delete
    suspend fun deleteRecurringBill(bill: RecurringBill)

    @Query("DELETE FROM recurring_bills")
    suspend fun deleteAllRecurringBills()

    @Query("DELETE FROM accounts")
    suspend fun deleteAllAccounts()

    // Invoices (Persistent Storage)
    @Query("SELECT * FROM invoices ORDER BY date DESC, id DESC")
    fun getAllInvoices(): Flow<List<com.example.data.model.InvoiceRecord>>

    @Query("SELECT * FROM invoices ORDER BY date DESC, id DESC")
    suspend fun getAllInvoicesSnapshot(): List<com.example.data.model.InvoiceRecord>

    @Query("SELECT * FROM invoices WHERE invoiceNumber = :invoiceNumber LIMIT 1")
    suspend fun getInvoiceByNumber(invoiceNumber: String): com.example.data.model.InvoiceRecord?

    @Query("SELECT * FROM invoices WHERE transactionId = :transactionId LIMIT 1")
    suspend fun getInvoiceByTransactionId(transactionId: Long): com.example.data.model.InvoiceRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: com.example.data.model.InvoiceRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<com.example.data.model.InvoiceRecord>)

    @Update
    suspend fun updateInvoice(invoice: com.example.data.model.InvoiceRecord)

    @Query("UPDATE invoices SET pdfFilePath = :pdfPath, updatedAt = :updatedAt WHERE invoiceNumber = :invoiceNumber")
    suspend fun updateInvoicePdfPath(invoiceNumber: String, pdfPath: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM invoices")
    suspend fun deleteAllInvoices()

    // P2P Payment Requests (UID / QR with balance-checked accept)
    @Query("SELECT * FROM p2p_payment_requests ORDER BY createdAt DESC, id DESC")
    fun getAllP2pRequests(): Flow<List<com.example.data.model.P2pPaymentRequest>>

    @Query("SELECT * FROM p2p_payment_requests ORDER BY createdAt DESC, id DESC")
    suspend fun getAllP2pRequestsSnapshot(): List<com.example.data.model.P2pPaymentRequest>

    @Query("SELECT * FROM p2p_payment_requests WHERE requestId = :requestId LIMIT 1")
    suspend fun getP2pRequestById(requestId: String): com.example.data.model.P2pPaymentRequest?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertP2pRequest(request: com.example.data.model.P2pPaymentRequest): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertP2pRequests(requests: List<com.example.data.model.P2pPaymentRequest>)

    @Update
    suspend fun updateP2pRequest(request: com.example.data.model.P2pPaymentRequest)

    @Query("DELETE FROM p2p_payment_requests")
    suspend fun deleteAllP2pRequests()
}
