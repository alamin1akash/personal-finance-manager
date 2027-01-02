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
import com.example.data.model.InvoiceRecord
import com.example.data.model.JournalEntry
import com.example.data.model.Loan
import com.example.data.model.LoanPayment
import com.example.data.model.LoanStatus
import com.example.data.model.LoanType
import com.example.data.model.P2pPaymentRequest
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.RecurringBill
import com.example.data.model.SavingsGoal
import com.example.data.model.Transaction
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionRevision
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceBackupSnapshot
import com.example.data.repository.FinanceRepository
import com.example.data.repository.TransactionOperationResult
import com.example.domain.LedgerEngine
import com.example.domain.Money
import com.example.util.AppLanguage
import com.example.util.AutoSyncManager
import com.example.util.BankMessageParser
import com.example.util.CurrencyFormatter
import com.example.util.FinanceNotificationHelper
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
        val sessionStore = com.example.cloud.SecureSessionStore(application)
        repository = FinanceRepository(
            dao = database.financeDao(),
            ledgerDao = database.ledgerDao(),
            database = database
        ).apply {
            isCloudSyncEnabledProvider = {
                com.example.cloud.SupabaseConfig.isConfigured && sessionStore.loadSession() != null
            }
        }
        // Prepopulate if first launch
        viewModelScope.launch {
            AppDatabase.prepopulateDatabase(database.financeDao())
        }
        // Trigger background cloud sync automatically whenever new outbox records are queued
        viewModelScope.launch {
            var lastCount = 0
            repository.pendingOutboxCount.collect { count ->
                if (count > lastCount && com.example.cloud.SupabaseConfig.isConfigured && sessionStore.loadSession() != null) {
                    com.example.sync.CloudSyncScheduler.triggerImmediateSync(getApplication())
                }
                lastCount = count
            }
        }
    }

    // Language state (persisted per user across restarts and logout/login)
    private var activeUserId: String = "local_default"
    private val _language = MutableStateFlow(
        com.example.util.ThemePreferenceManager.getLanguage(application, activeUserId)
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    fun switchUserPreferences(userId: String) {
        activeUserId = userId.ifBlank { "local_default" }
        _language.value = com.example.util.ThemePreferenceManager.getLanguage(getApplication(), activeUserId)
    }

    fun toggleLanguage() {
        val all = AppLanguage.entries
        val next = all[(all.indexOf(_language.value) + 1) % all.size]
        setLanguage(next)
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        com.example.util.ThemePreferenceManager.setLanguage(getApplication(), lang, activeUserId)
    }

    // Theme mode preference (Light / Dark / System)
    private val _themeMode = MutableStateFlow(
        com.example.util.ThemePreferenceManager.getThemeMode(application)
    )
    val themeMode: StateFlow<com.example.util.AppThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: com.example.util.AppThemeMode) {
        _themeMode.value = mode
        com.example.util.ThemePreferenceManager.setThemeMode(getApplication(), mode)
    }

    // Balance privacy masking toggle
    private val _hideBalances = MutableStateFlow(
        com.example.util.ThemePreferenceManager.isBalanceHidden(application)
    )
    val hideBalances: StateFlow<Boolean> = _hideBalances.asStateFlow()

    fun toggleHideBalances() {
        val next = !_hideBalances.value
        _hideBalances.value = next
        com.example.util.ThemePreferenceManager.setBalanceHidden(getApplication(), next)
    }

    // Base flows
    val allAccounts: StateFlow<List<Account>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedAccounts: StateFlow<List<Account>> = repository.archivedAccounts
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

    val allRecurringBills: StateFlow<List<RecurringBill>> = repository.allRecurringBills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _budgetAlertEvent = MutableStateFlow<Pair<String, Boolean>?>(null)
    val budgetAlertEvent: StateFlow<Pair<String, Boolean>?> = _budgetAlertEvent.asStateFlow()

    fun clearBudgetAlertEvent() {
        _budgetAlertEvent.value = null
    }

    val pendingTransactions: StateFlow<List<PendingTransaction>> = repository.pendingTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPendingTransactions: StateFlow<List<PendingTransaction>> = repository.allPendingTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingCount: StateFlow<Int> = repository.pendingCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val journalEntries: StateFlow<List<JournalEntry>> = repository.allJournalEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactionRevisions: StateFlow<List<TransactionRevision>> = repository.allRevisions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingOutboxCount: StateFlow<Int> = repository.pendingOutboxCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allInvoices: StateFlow<List<InvoiceRecord>> = repository.allInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allP2pRequests: StateFlow<List<P2pPaymentRequest>> = repository.allP2pRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createPaymentRequest(
        targetUserId: String,
        amount: Double,
        note: String = "",
        accountId: Long? = null,
        onComplete: (P2pPaymentRequest?) -> Unit = {}
    ) {
        viewModelScope.launch {
            val profile = com.example.util.UserProfileStore(getApplication()).loadProfile(activeUserId)
            val myUid = profile.userId.ifBlank { "USR-" + Math.abs(profile.fullName.hashCode()).toString().takeLast(6) }
            val req = repository.createP2pPaymentRequest(
                requesterUserId = myUid,
                requesterName = profile.fullName.ifBlank { "Requester" },
                payerUserId = targetUserId,
                amount = amount,
                note = note,
                requesterAccountId = accountId
            )
            onComplete(req)
        }
    }

    fun importP2pQrRequest(
        rawQrPayload: String,
        onComplete: (P2pPaymentRequest?) -> Unit
    ) {
        viewModelScope.launch {
            val req = repository.importOrSaveQrPaymentRequest(rawQrPayload)
            onComplete(req)
        }
    }

    fun acceptPaymentRequest(
        requestId: String,
        payerAccountId: Long,
        note: String = "",
        onResult: (TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val profile = com.example.util.UserProfileStore(getApplication()).loadProfile(activeUserId)
            val myUid = profile.userId.ifBlank { "USR-" + Math.abs(profile.fullName.hashCode()).toString().takeLast(6) }
            val result = repository.acceptP2pPaymentRequest(
                requestId = requestId,
                payerAccountId = payerAccountId,
                payerUserId = myUid,
                payerName = profile.fullName.ifBlank { "Payer" },
                note = note
            )
            onResult(result)
        }
    }

    fun declinePaymentRequest(
        requestId: String,
        reason: String = "Declined by user",
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val success = repository.declineP2pPaymentRequest(requestId, reason)
            onComplete(success)
        }
    }

    // Exact poysha wallet balances (converted to BDT Double strictly at the UI boundary)
    val accountBalancesPoysha: StateFlow<Map<Long, Long>> = combine(
        allAccounts,
        allTransactions,
        allLoans,
        allLoanPayments
    ) { accounts, transactions, loans, payments ->
        LedgerEngine.calculateWalletBalancesPoysha(accounts, transactions, loans, payments)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val accountBalances: StateFlow<Map<Long, Double>> = accountBalancesPoysha
        .combine(allAccounts) { poyshaMap, accounts ->
            accounts.associate { acc -> acc.id to Money.fromPoysha(poyshaMap[acc.id] ?: 0L) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Total Liquid Balance across accounts (summed strictly in poysha)
    val totalLiquidBalance: StateFlow<Double> = accountBalancesPoysha
        .combine(allAccounts) { balances, accounts ->
            val totalPoysha = accounts.fold(0L) { acc, wallet ->
                Money.add(acc, balances[wallet.id] ?: 0L)
            }
            Money.fromPoysha(totalPoysha)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Current month identifier e.g. "2026-10"
    val currentMonthYear: String
        get() = SimpleDateFormat("yyyy-MM", Locale.US).format(System.currentTimeMillis())

    // Month summary statistics: Exact poysha math, excludes Transfers & Loan Principal
    val monthlyStats: StateFlow<MonthlySummary> = allTransactions
        .combine(allBudgets) { transactions, _ ->
            val cal = Calendar.getInstance()
            val currentYear = cal.get(Calendar.YEAR)
            val currentMonth = cal.get(Calendar.MONTH)

            val monthStartCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, currentYear)
                set(Calendar.MONTH, currentMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val monthEndCal = Calendar.getInstance().apply {
                timeInMillis = monthStartCal.timeInMillis
                add(Calendar.MONTH, 1)
                add(Calendar.MILLISECOND, -1)
            }

            val totals = LedgerEngine.calculatePeriodTotalsPoysha(
                transactions = transactions,
                startMs = monthStartCal.timeInMillis,
                endMs = monthEndCal.timeInMillis
            )
            MonthlySummary(
                income = Money.fromPoysha(totals.incomePoysha),
                expense = Money.fromPoysha(totals.expensePoysha),
                netSavings = Money.fromPoysha(totals.netSavingsPoysha)
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthlySummary())

    // Loan metrics and Net Worth (computed strictly in poysha)
    val loanSummary: StateFlow<LoanMetrics> = combine(
        allLoans,
        allLoanPayments,
        accountBalancesPoysha,
        allAccounts
    ) { loans, payments, balancesPoysha, accounts ->
        val liquidPoysha = accounts.fold(0L) { acc, wallet ->
            Money.add(acc, balancesPoysha[wallet.id] ?: 0L)
        }
        var lentRemainingPoysha = 0L
        var borrowedRemainingPoysha = 0L
        var lentOriginalPoysha = 0L
        var borrowedOriginalPoysha = 0L
        for (loan in loans) {
            val principalPoysha = Money.toPoysha(loan.principalAmount)
            val remainingPoysha = LedgerEngine.calculateLoanRemainingPoysha(loan, payments)
            if (loan.type == LoanType.LENT) {
                lentOriginalPoysha = Money.add(lentOriginalPoysha, principalPoysha)
                if (loan.status == LoanStatus.ACTIVE) {
                    lentRemainingPoysha = Money.add(lentRemainingPoysha, remainingPoysha)
                }
            } else {
                borrowedOriginalPoysha = Money.add(borrowedOriginalPoysha, principalPoysha)
                if (loan.status == LoanStatus.ACTIVE) {
                    borrowedRemainingPoysha = Money.add(borrowedRemainingPoysha, remainingPoysha)
                }
            }
        }
        val netWorthPoysha = Money.subtract(
            Money.add(liquidPoysha, lentRemainingPoysha),
            borrowedRemainingPoysha
        )
        LoanMetrics(
            totalLentRemaining = Money.fromPoysha(lentRemainingPoysha),
            totalBorrowedRemaining = Money.fromPoysha(borrowedRemainingPoysha),
            totalLentOriginal = Money.fromPoysha(lentOriginalPoysha),
            totalBorrowedOriginal = Money.fromPoysha(borrowedOriginalPoysha),
            netWorth = Money.fromPoysha(netWorthPoysha)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LoanMetrics())

    suspend fun getBackupSnapshot(): FinanceBackupSnapshot = repository.createBackupSnapshot()

    suspend fun restoreBackupSnapshot(snapshot: FinanceBackupSnapshot) {
        repository.restoreFromBackupSnapshot(snapshot)
    }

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
            if (result is TransactionOperationResult.Success && type == TransactionType.EXPENSE && categoryId != null) {
                evaluateBudgetAlert(categoryId = categoryId, expenseDateMillis = date, addedAmount = amount)
            }
            onResult(result)
        }
    }

    private fun evaluateBudgetAlert(categoryId: Long, expenseDateMillis: Long, addedAmount: Double) {
        val monthYear = SimpleDateFormat("yyyy-MM", Locale.US).format(expenseDateMillis)
        val budget = allBudgets.value.firstOrNull {
            it.categoryId == categoryId && it.monthYear == monthYear && it.amount > 0.0
        } ?: return

        val cal = Calendar.getInstance().apply { timeInMillis = expenseDateMillis }
        val targetYear = cal.get(Calendar.YEAR)
        val targetMonth = cal.get(Calendar.MONTH)

        // Sum existing month expenses in exact integer poysha, ensuring newly added amount is counted even if Flow hasn't emitted yet
        val existingPoysha = allTransactions.value.fold(0L) { acc, tx ->
            if (tx.type == TransactionType.EXPENSE && tx.categoryId == categoryId) {
                cal.timeInMillis = tx.date
                if (cal.get(Calendar.YEAR) == targetYear && cal.get(Calendar.MONTH) == targetMonth) {
                    Money.add(acc, Money.toPoysha(tx.amount))
                } else acc
            } else acc
        }
        val spentPoysha = Money.add(existingPoysha, Money.toPoysha(addedAmount))
        val limitPoysha = Money.toPoysha(budget.amount)
        if (limitPoysha <= 0L) return

        val ratio = spentPoysha.toDouble() / limitPoysha.toDouble()
        val thresholdPct = when {
            ratio >= 1.0 -> 100
            ratio >= 0.8 -> 80
            else -> return
        }

        val app = getApplication<Application>()
        if (!FinanceNotificationHelper.shouldAlertBudget(app, monthYear, categoryId, thresholdPct)) {
            return
        }

        val isBn = _language.value == AppLanguage.BN
        val category = allCategories.value.firstOrNull { it.id == categoryId }
        val catName = category?.let { if (isBn) it.nameBn else it.name } ?: if (isBn) "ক্যাটাগরি" else "Category"
        val pctInt = (ratio * 100).toInt()
        val spentText = CurrencyFormatter.format(Money.fromPoysha(spentPoysha), isBn)
        val limitText = CurrencyFormatter.format(budget.amount, isBn)

        val title = if (thresholdPct >= 100) {
            if (isBn) "বাজেট অতিক্রম করেছে: $catName" else "Budget Exceeded: $catName"
        } else {
            if (isBn) "বাজেট সতর্কতা (${CurrencyFormatter.toBengaliDigits(pctInt.toString())}%): $catName"
            else "Budget Warning ($pctInt%): $catName"
        }
        val body = if (isBn) {
            "ব্যয় $spentText / বাজেট $limitText"
        } else {
            "Spent $spentText of $limitText monthly limit"
        }

        FinanceNotificationHelper.showBudgetAlertNotification(
            context = app,
            categoryId = categoryId,
            thresholdPct = thresholdPct,
            title = title,
            body = body
        )
        _budgetAlertEvent.value = "$title • $body" to (thresholdPct >= 100)
    }

    fun saveRecurringBill(bill: RecurringBill) {
        viewModelScope.launch {
            if (bill.id == 0L) {
                repository.insertRecurringBill(bill)
            } else {
                repository.updateRecurringBill(bill)
            }
        }
    }

    fun deleteRecurringBill(bill: RecurringBill) {
        viewModelScope.launch {
            repository.deleteRecurringBill(bill)
        }
    }

    fun toggleRecurringBillActive(bill: RecurringBill, isActive: Boolean) {
        viewModelScope.launch {
            repository.updateRecurringBill(bill.copy(isActive = isActive))
        }
    }

    fun markRecurringBillPaid(
        bill: RecurringBill,
        onResult: (TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val txNote = listOf(bill.title, bill.note.trim())
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            val result = repository.recordExpense(
                amount = bill.amount,
                accountId = bill.accountId,
                categoryId = bill.categoryId,
                date = now,
                note = txNote
            )
            if (result is TransactionOperationResult.Success) {
                val updated = bill.copy(
                    nextDueDateMillis = bill.computeNextDueDate(),
                    lastPaidAt = now
                )
                repository.updateRecurringBill(updated)
                bill.categoryId?.let { catId ->
                    evaluateBudgetAlert(categoryId = catId, expenseDateMillis = now, addedAmount = bill.amount)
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
        senderKeywords: String = "",
        onResult: (Result<Long>) -> Unit = {}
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
            try {
                val id = repository.insertAccount(account)
                onResult(Result.success(id))
            } catch (e: IllegalStateException) {
                val msg = e.message ?: "Only one Cash wallet is allowed."
                _budgetAlertEvent.value = msg to true
                onResult(Result.failure(e))
            }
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
            try {
                repository.updateAccount(updated)
            } catch (e: IllegalStateException) {
                _budgetAlertEvent.value = (e.message ?: "Only one Cash wallet is allowed.") to true
            }
        }
    }

    fun updateAccount(
        account: Account,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.updateAccount(account)
                onResult(Result.success(Unit))
            } catch (e: IllegalStateException) {
                val msg = e.message ?: "Only one Cash wallet is allowed."
                _budgetAlertEvent.value = msg to true
                onResult(Result.failure(e))
            }
        }
    }

    fun archiveAccount(account: Account) {
        viewModelScope.launch {
            repository.archiveAccount(account)
        }
    }

    fun restoreAccount(
        account: Account,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.restoreAccount(account)
                onResult(Result.success(Unit))
            } catch (e: IllegalStateException) {
                val msg = e.message ?: "Only one Cash wallet is allowed."
                _budgetAlertEvent.value = msg to true
                onResult(Result.failure(e))
            }
        }
    }

    suspend fun countLinkedRecordsForAccount(accountId: Long): Int =
        repository.countLinkedRecordsForAccount(accountId)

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

    private fun resolveFeeCategoryId(): Long? = allCategories.value.firstOrNull {
        it.type == CategoryType.EXPENSE &&
            (it.name.contains("other", ignoreCase = true) || it.name.contains("utilit", ignoreCase = true))
    }?.id

    fun approvePendingTransaction(
        pending: PendingTransaction,
        accountId: Long,
        categoryId: Long?,
        toAccountId: Long? = null,
        bypassBalanceCheck: Boolean = false,
        onResult: (TransactionOperationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val res = repository.approvePendingTransaction(
                pending = pending,
                accountId = accountId,
                categoryId = categoryId,
                toAccountId = toAccountId,
                markAsAutoPosted = false,
                bypassBalanceCheck = bypassBalanceCheck,
                recordFeeSeparately = AutoSyncManager.isSeparateFeeEnabled(app),
                feeCategoryId = resolveFeeCategoryId()
            )
            if (res is TransactionOperationResult.Success) {
                if (pending.merchantKey.isNotBlank() && categoryId != null && pending.type != TransactionType.TRANSFER) {
                    AutoSyncManager.learnMerchantCategory(app, pending.merchantKey, categoryId)
                }
                AutoSyncManager.cancelNotification(app, pending.id)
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
            val app = getApplication<Application>()
            val res = repository.reconcileBalanceAndApprove(
                pending = pending,
                accountId = accountId,
                categoryId = categoryId,
                recordFeeSeparately = AutoSyncManager.isSeparateFeeEnabled(app),
                feeCategoryId = resolveFeeCategoryId()
            )
            if (res is TransactionOperationResult.Success) {
                if (pending.merchantKey.isNotBlank() && categoryId != null && pending.type != TransactionType.TRANSFER) {
                    AutoSyncManager.learnMerchantCategory(app, pending.merchantKey, categoryId)
                }
                AutoSyncManager.cancelNotification(app, pending.id)
            }
            onResult(res)
        }
    }

    fun undoPendingTransaction(
        pending: PendingTransaction,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val undone = repository.undoPostedPendingTransaction(pending)
            if (undone) {
                AutoSyncManager.cancelNotification(getApplication(), pending.id)
            }
            onDone(undone)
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
            val app = getApplication<Application>()
            val separateFee = AutoSyncManager.isSeparateFeeEnabled(app)
            val feeCatId = resolveFeeCategoryId()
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
                    bypassBalanceCheck = false,
                    recordFeeSeparately = separateFee,
                    feeCategoryId = feeCatId
                )
                if (res is TransactionOperationResult.Success) {
                    if (item.merchantKey.isNotBlank() && item.suggestedCategoryId != null && item.type != TransactionType.TRANSFER) {
                        AutoSyncManager.learnMerchantCategory(app, item.merchantKey, item.suggestedCategoryId)
                    }
                    AutoSyncManager.cancelNotification(app, item.id)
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
            val app = getApplication<Application>()
            val customRules = AutoSyncManager.getCustomRules(app)
            val parsed = BankMessageParser.parse(
                senderTitle = senderTitle.trim(),
                bodyText = bodyText.trim(),
                timestamp = System.currentTimeMillis(),
                customRules = customRules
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
            val matchedAcc = BankMessageParser.matchWallet(parsed, accounts, customRules)
            val merchantKey = BankMessageParser.normalizeMerchantKey(parsed.merchantOrParty)
            val learnedCatId = if (merchantKey.isNotBlank()) {
                AutoSyncManager.getLearnedCategoryId(app, merchantKey)
            } else null
            val suggestedCat = learnedCatId
                ?.let { id -> categories.firstOrNull { it.id == id } }
                ?: BankMessageParser.suggestCategory(parsed, categories)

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
                detectedAt = System.currentTimeMillis(),
                merchantKey = merchantKey
            )
            val id = repository.insertPendingTransaction(pending)
            if (id <= 0L) {
                onResult(MessageIngestResult.Duplicate(parsed.trxId.ifBlank { parsed.sourceApp }))
                return@launch
            }

            val savedPending = pending.copy(id = id)
            AutoSyncManager.recordDetection(app, parsed.sourceApp)

            // Auto-pair Bank <-> MFS transfers if enabled
            if (AutoSyncManager.isAutoPairTransferEnabled(app)) {
                val existing = repository.getPendingTransactionsSnapshot()
                val pairCandidate = BankMessageParser.findTransferPairCandidate(savedPending, existing)
                if (pairCandidate != null) {
                    val outgoing = if (savedPending.type == TransactionType.EXPENSE) savedPending else pairCandidate
                    val incoming = if (savedPending.type == TransactionType.INCOME) savedPending else pairCandidate
                    val merged = repository.pairAsTransfer(outgoing, incoming)
                    onResult(MessageIngestResult.PairedTransfer(merged))
                    return@launch
                }
            }

            onResult(MessageIngestResult.Added(savedPending, matchedAcc?.name))
        }
    }

    fun recordInvoicePdfPath(invoiceNumber: String, pdfPath: String) {
        if (invoiceNumber.isBlank() || pdfPath.isBlank()) return
        viewModelScope.launch {
            repository.updateInvoicePdfPath(invoiceNumber, pdfPath)
        }
    }
}

sealed interface MessageIngestResult {
    data class Added(val pending: PendingTransaction, val matchedWalletName: String?) : MessageIngestResult
    data class PairedTransfer(val pending: PendingTransaction) : MessageIngestResult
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
