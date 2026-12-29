package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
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
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import com.example.data.repository.TransactionOperationResult
import com.example.util.AppLanguage
import com.example.util.AutoSyncManager
import com.example.util.BankMessageParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class FinanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FinanceRepository

    init {
        val database = AppDatabase.getDatabase(application, viewModelScope)
        repository = FinanceRepository(database.financeDao())
        // Prepopulate if first launch
        viewModelScope.launch {
            AppDatabase.prepopulateDatabase(database.financeDao())
        }
    }

    // Language state
    private val _language = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    fun toggleLanguage() {
        _language.value = if (_language.value == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
    }

    // Base flows
    val allAccounts: StateFlow<List<Account>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLoans: StateFlow<List<Loan>> = repository.allLoans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLoanPayments: StateFlow<List<LoanPayment>> = repository.allLoanPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBudgets: StateFlow<List<Budget>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSavingsGoals: StateFlow<List<SavingsGoal>> = repository.allSavingsGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingTransactions: StateFlow<List<PendingTransaction>> = repository.pendingTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPendingTransactions: StateFlow<List<PendingTransaction>> = repository.allPendingTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingCount: StateFlow<Int> = repository.pendingCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Map of account balances: calculated accurately preventing double counts
    val accountBalances: StateFlow<Map<Long, Double>> = combine(
        allAccounts,
        allTransactions,
        allLoans,
        allLoanPayments
    ) { accounts, transactions, loans, payments ->
        val balances = mutableMapOf<Long, Double>()
        for (acc in accounts) {
            balances[acc.id] = acc.initialBalance
        }

        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    val curr = balances[tx.accountId] ?: 0.0
                    balances[tx.accountId] = curr + tx.amount
                }
                TransactionType.EXPENSE -> {
                    val curr = balances[tx.accountId] ?: 0.0
                    balances[tx.accountId] = curr - tx.amount
                }
                TransactionType.TRANSFER -> {
                    // Outgoing from accountId
                    val fromCurr = balances[tx.accountId] ?: 0.0
                    balances[tx.accountId] = fromCurr - tx.amount
                    // Incoming to toAccountId
                    tx.toAccountId?.let { toId ->
                        val toCurr = balances[toId] ?: 0.0
                        balances[toId] = toCurr + tx.amount
                    }
                }
            }
        }

        // Loans initial impact on account
        for (loan in loans) {
            val curr = balances[loan.accountId] ?: 0.0
            if (loan.type == LoanType.LENT) {
                // User gave money to someone: decreases balance
                balances[loan.accountId] = curr - loan.principalAmount
            } else {
                // User borrowed money: increases liquid balance
                balances[loan.accountId] = curr + loan.principalAmount
            }
        }

        // Loan repayments and collections
        val loanMap = loans.associateBy { it.id }
        for (pmt in payments) {
            val loan = loanMap[pmt.loanId]
            if (loan != null) {
                val curr = balances[pmt.accountId] ?: 0.0
                if (loan.type == LoanType.LENT) {
                    // Collecting lent money back: cash enters user account
                    balances[pmt.accountId] = curr + pmt.amount
                } else {
                    // Repaying borrowed money: cash leaves user account
                    balances[pmt.accountId] = curr - pmt.amount
                }
            }
        }

        balances
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Total Liquid Balance across accounts
    val totalLiquidBalance: StateFlow<Double> = accountBalances
        .combine(allAccounts) { balances, accounts ->
            accounts.sumOf { balances[it.id] ?: 0.0 }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Current month identifier e.g. "2026-10"
    val currentMonthYear: String
        get() = SimpleDateFormat("yyyy-MM", Locale.US).format(System.currentTimeMillis())

    // Month summary statistics: Excludes Transfers & Excludes Loan Principal (Prevents Double Counting!)
    val monthlyStats: StateFlow<MonthlySummary> = allTransactions
        .combine(allBudgets) { transactions, _ ->
            val cal = Calendar.getInstance()
            val currentYear = cal.get(Calendar.YEAR)
            val currentMonth = cal.get(Calendar.MONTH)

            var income = 0.0
            var expense = 0.0

            for (tx in transactions) {
                cal.timeInMillis = tx.date
                if (cal.get(Calendar.YEAR) == currentYear && cal.get(Calendar.MONTH) == currentMonth) {
                    when (tx.type) {
                        TransactionType.INCOME -> income += tx.amount
                        TransactionType.EXPENSE -> expense += tx.amount
                        TransactionType.TRANSFER -> {
                            // STRICTLY EXCLUDED from income/expense to prevent double counting
                        }
                    }
                }
            }
            MonthlySummary(
                income = income,
                expense = expense,
                netSavings = income - expense
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthlySummary())

    // Loan metrics and Net Worth
    val loanSummary: StateFlow<LoanMetrics> = combine(
        allLoans,
        totalLiquidBalance
    ) { loans, liquid ->
        var totalLentRemaining = 0.0
        var totalBorrowedRemaining = 0.0
        var totalLentOriginal = 0.0
        var totalBorrowedOriginal = 0.0
        for (loan in loans) {
            if (loan.type == LoanType.LENT) {
                totalLentOriginal += loan.principalAmount
                if (loan.status == LoanStatus.ACTIVE) {
                    totalLentRemaining += loan.remainingAmount
                }
            } else {
                totalBorrowedOriginal += loan.principalAmount
                if (loan.status == LoanStatus.ACTIVE) {
                    totalBorrowedRemaining += loan.remainingAmount
                }
            }
        }
        val netWorth = liquid + totalLentRemaining - totalBorrowedRemaining
        LoanMetrics(
            totalLentRemaining = totalLentRemaining,
            totalBorrowedRemaining = totalBorrowedRemaining,
            totalLentOriginal = totalLentOriginal,
            totalBorrowedOriginal = totalBorrowedOriginal,
            netWorth = netWorth
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LoanMetrics())

    // Detailed transactions combining account & category data
    val transactionDetails: StateFlow<List<TransactionDetail>> = combine(
        allTransactions,
        allAccounts,
        allCategories
    ) { transactions, accounts, categories ->
        val accMap = accounts.associateBy { it.id }
        val catMap = categories.associateBy { it.id }
        transactions.map { tx ->
            TransactionDetail(
                transaction = tx,
                account = accMap[tx.accountId],
                toAccount = tx.toAccountId?.let { accMap[it] },
                category = tx.categoryId?.let { catMap[it] }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Action Methods ---

    fun getAccountBalance(accountId: Long): Double {
        return accountBalances.value[accountId] ?: 0.0
    }

    fun addTransaction(
        type: TransactionType,
        amount: Double,
        accountId: Long,
        toAccountId: Long? = null,
        categoryId: Long? = null,
        date: Long = System.currentTimeMillis(),
        note: String = "",
        onResult: (com.example.data.repository.TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = when (type) {
                TransactionType.INCOME -> repository.recordIncome(amount, accountId, categoryId, date, note)
                TransactionType.EXPENSE -> repository.recordExpense(amount, accountId, categoryId, date, note)
                TransactionType.TRANSFER -> {
                    if (toAccountId == null) {
                        com.example.data.repository.TransactionOperationResult.Error("Destination account required")
                    } else {
                        repository.executeTransfer(accountId, toAccountId, amount, date, note)
                    }
                }
            }
            onResult(result)
        }
    }

    fun updateTransaction(
        transaction: Transaction,
        onResult: (com.example.data.repository.TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.updateTransactionWithValidation(transaction)
            onResult(result)
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun transferMoney(
        fromAccountId: Long,
        toAccountId: Long,
        amount: Double,
        date: Long = System.currentTimeMillis(),
        note: String = "",
        onResult: (com.example.data.repository.TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.executeTransfer(fromAccountId, toAccountId, amount, date, note)
            onResult(result)
        }
    }

    fun addAccount(
        name: String,
        nameBn: String,
        type: AccountType,
        initialBalance: Double,
        openingBalanceDate: Long = System.currentTimeMillis(),
        colorHex: String,
        iconName: String,
        last4Digits: String = "",
        senderKeywords: String = ""
    ) {
        viewModelScope.launch {
            val account = Account(
                name = name,
                nameBn = nameBn.ifBlank { name },
                type = type,
                initialBalance = initialBalance,
                openingBalanceDate = openingBalanceDate,
                colorHex = colorHex,
                iconName = iconName,
                last4Digits = last4Digits.trim(),
                senderKeywords = senderKeywords.trim()
            )
            repository.insertAccount(account)
        }
    }

    fun updateAccountOpeningBalance(
        account: Account,
        newInitialBalance: Double,
        newOpeningBalanceDate: Long
    ) {
        viewModelScope.launch {
            val updated = account.copy(
                initialBalance = newInitialBalance,
                openingBalanceDate = newOpeningBalanceDate
            )
            repository.updateAccount(updated)
        }
    }

    fun updateAccount(account: Account) {
        viewModelScope.launch {
            repository.updateAccount(account)
        }
    }

    fun deleteAccount(account: Account) {
        viewModelScope.launch {
            repository.deleteAccount(account)
        }
    }

    fun getPaymentsForLoan(loanId: Long): Flow<List<LoanPayment>> =
        repository.getPaymentsForLoan(loanId)

    fun addLoan(
        personName: String,
        phone: String,
        type: LoanType,
        principalAmount: Double,
        accountId: Long,
        date: Long,
        dueDate: Long? = null,
        note: String = "",
        onResult: (com.example.data.repository.TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.recordLoanCreation(
                personName = personName,
                phone = phone,
                type = type,
                principalAmount = principalAmount,
                accountId = accountId,
                date = date,
                dueDate = dueDate,
                note = note
            )
            onResult(result)
        }
    }

    fun recordLoanPayment(
        loan: Loan,
        paymentAmount: Double,
        accountId: Long,
        date: Long,
        note: String = "",
        onResult: (com.example.data.repository.TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.recordLoanPayment(loan, paymentAmount, accountId, date, note)
            onResult(result)
        }
    }

    fun deleteLoan(loan: Loan) {
        viewModelScope.launch {
            repository.deleteLoanWithHistory(loan)
        }
    }

    fun updateLoan(loan: Loan) {
        viewModelScope.launch {
            repository.updateLoan(loan)
        }
    }

    fun setBudget(
        categoryId: Long,
        monthYear: String,
        amount: Double
    ) {
        viewModelScope.launch {
            val existing = allBudgets.value.find { it.categoryId == categoryId && it.monthYear == monthYear }
            if (existing != null) {
                repository.updateBudget(existing.copy(amount = amount))
            } else {
                repository.insertBudget(Budget(categoryId = categoryId, monthYear = monthYear, amount = amount))
            }
        }
    }

    fun deleteBudget(budget: Budget) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
        }
    }

    fun addSavingsGoal(
        name: String,
        nameBn: String,
        targetAmount: Double,
        targetDate: Long? = null,
        colorHex: String = "#0F5132",
        iconName: String = "savings"
    ) {
        viewModelScope.launch {
            val goal = SavingsGoal(
                name = name,
                nameBn = nameBn.ifBlank { name },
                targetAmount = targetAmount,
                currentAmount = 0.0,
                targetDate = targetDate,
                colorHex = colorHex,
                iconName = iconName
            )
            repository.insertSavingsGoal(goal)
        }
    }

    fun adjustSavingsGoal(goal: SavingsGoal, delta: Double) {
        viewModelScope.launch {
            repository.adjustSavingsGoal(goal, delta)
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoal) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
        }
    }

    // ---- Auto-Sync (SMS / Bank Notification) Actions ----

    fun approvePendingTransaction(
        pending: PendingTransaction,
        accountId: Long,
        categoryId: Long?,
        toAccountId: Long? = null,
        bypassBalanceCheck: Boolean = false,
        onResult: (TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.approvePendingTransaction(
                pending = pending,
                accountId = accountId,
                categoryId = categoryId,
                toAccountId = toAccountId,
                markAsAutoPosted = false,
                bypassBalanceCheck = bypassBalanceCheck
            )
            if (res is TransactionOperationResult.Success) {
                AutoSyncManager.cancelNotification(getApplication(), pending.id)
            }
            onResult(res)
        }
    }

    fun reconcileAndApprovePending(
        pending: PendingTransaction,
        accountId: Long,
        categoryId: Long?,
        onResult: (TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.reconcileBalanceAndApprove(pending, accountId, categoryId)
            if (res is TransactionOperationResult.Success) {
                AutoSyncManager.cancelNotification(getApplication(), pending.id)
            }
            onResult(res)
        }
    }

    fun dismissPendingTransaction(pending: PendingTransaction) {
        viewModelScope.launch {
            repository.dismissPendingTransaction(pending)
            AutoSyncManager.cancelNotification(getApplication(), pending.id)
        }
    }

    fun clearProcessedPendingTransactions() {
        viewModelScope.launch {
            repository.clearProcessedPendingTransactions()
        }
    }

    fun approveAllMatchedPending(onDone: (approved: Int, skipped: Int) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            var approved = 0
            var skipped = 0
            val items = pendingTransactions.value
            for (item in items) {
                val accId = item.matchedAccountId
                if (accId == null || (item.type == TransactionType.TRANSFER && item.matchedToAccountId == null)) {
                    skipped++
                    continue
                }
                val res = repository.approvePendingTransaction(
                    pending = item,
                    accountId = accId,
                    categoryId = item.suggestedCategoryId,
                    toAccountId = item.matchedToAccountId,
                    markAsAutoPosted = false,
                    bypassBalanceCheck = false
                )
                if (res is TransactionOperationResult.Success) {
                    AutoSyncManager.cancelNotification(getApplication(), item.id)
                    approved++
                } else {
                    skipped++
                }
            }
            onDone(approved, skipped)
        }
    }

    fun ingestRawBankMessage(
        senderTitle: String,
        bodyText: String,
        onResult: (MessageIngestResult) -> Unit
    ) {
        viewModelScope.launch {
            val parsed = BankMessageParser.parse(
                senderTitle = senderTitle.trim(),
                bodyText = bodyText.trim(),
                timestamp = System.currentTimeMillis()
            )
            if (parsed == null) {
                onResult(MessageIngestResult.UnrecognizedOrBlocked)
                return@launch
            }
            if (repository.getPendingByDedupKey(parsed.dedupKey) != null) {
                onResult(MessageIngestResult.Duplicate(parsed.trxId.ifBlank { parsed.sourceApp }))
                return@launch
            }

            val accounts = allAccounts.value
            val categories = allCategories.value
            val matchedAcc = BankMessageParser.matchWallet(parsed, accounts)
            val suggestedCat = BankMessageParser.suggestCategory(parsed, categories)

            val noteParts = mutableListOf<String>()
            if (parsed.merchantOrParty.isNotBlank()) noteParts.add(parsed.merchantOrParty)
            if (parsed.trxId.isNotBlank()) noteParts.add("TrxID: ${parsed.trxId}")
            if (parsed.fee > 0.0) noteParts.add("Fee: ${parsed.fee}")
            val note = noteParts.joinToString(" • ").ifBlank { "${parsed.sourceApp} Auto-Sync" }

            val pending = PendingTransaction(
                sourceApp = parsed.sourceApp,
                senderTitle = parsed.senderTitle,
                type = parsed.type,
                amount = parsed.amount,
                fee = parsed.fee,
                matchedAccountId = matchedAcc?.id,
                suggestedCategoryId = suggestedCat?.id,
                accountLast4 = parsed.accountLast4,
                trxId = parsed.trxId,
                reportedBalance = parsed.reportedBalance,
                note = note,
                snippet = parsed.snippet,
                confidence = parsed.confidence,
                status = PendingTxStatus.PENDING,
                dedupKey = parsed.dedupKey,
                detectedAt = System.currentTimeMillis()
            )
            val id = repository.insertPendingTransaction(pending)
            if (id <= 0L) {
                onResult(MessageIngestResult.Duplicate(parsed.trxId.ifBlank { parsed.sourceApp }))
            } else {
                AutoSyncManager.recordDetection(getApplication(), parsed.sourceApp)
                onResult(MessageIngestResult.Added(pending.copy(id = id), matchedAcc?.name))
            }
        }
    }
}

sealed interface MessageIngestResult {
    data class Added(val pending: PendingTransaction, val matchedWalletName: String?) : MessageIngestResult
    data class Duplicate(val ref: String) : MessageIngestResult
    data object UnrecognizedOrBlocked : MessageIngestResult
}

data class MonthlySummary(
    val income: Double = 0.0,
    val expense: Double = 0.0,
    val netSavings: Double = 0.0
)

data class LoanMetrics(
    val totalLentRemaining: Double = 0.0, // Money people owe me (Receivable)
    val totalBorrowedRemaining: Double = 0.0, // Money I owe people (Liability)
    val totalLentOriginal: Double = 0.0,
    val totalBorrowedOriginal: Double = 0.0,
    val netWorth: Double = 0.0
)
