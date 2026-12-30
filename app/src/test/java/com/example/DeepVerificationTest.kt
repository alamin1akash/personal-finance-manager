package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.cloud.AuthUiState
import com.example.cloud.CloudSession
import com.example.cloud.PhoneAuthManager
import com.example.cloud.SecureSessionStore
import com.example.cloud.SupabaseConfig
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.AllowanceRequest
import com.example.data.model.AllowanceRequestStatus
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.FamilyGroup
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyRole
import com.example.data.model.JournalEntryType
import com.example.data.model.LoanStatus
import com.example.data.model.LoanType
import com.example.data.model.MoneyRequest
import com.example.data.model.MoneyRequestStatus
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.SavingsGoal
import com.example.data.model.SubCategory
import com.example.data.model.Transaction
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.data.model.WalletOwnershipMode
import com.example.data.repository.FinanceRepository
import com.example.data.repository.TransactionOperationResult
import com.example.domain.LedgerEngine
import com.example.domain.Money
import com.example.ui.screens.FamilyFlowFilter
import com.example.ui.screens.FamilyFlowKind
import com.example.ui.screens.FamilyReportCalculator
import com.example.ui.screens.FamilyReportPeriod
import com.example.ui.theme.AppIconBrandingManager
import com.example.ui.theme.AppIconBrandingStore
import com.example.ui.theme.AppIconPreset
import com.example.ui.theme.CardMaterialStyle
import com.example.ui.theme.DynamicThemeStore
import com.example.ui.theme.ThemeAccent
import com.example.ui.theme.ThemeConfig
import com.example.ui.theme.ThemeStudioManager
import com.example.util.AppLanguage
import com.example.util.BackgroundGraceTracker
import com.example.util.BiometricAuthManager
import com.example.util.CurrencyFormatter
import com.example.util.LaunchDestination
import com.example.util.LaunchFlowController
import com.example.util.PinVerifyResult
import com.example.util.ThemePreferenceManager
import com.example.util.UserProfileManager
import com.example.util.UserProfileStore
import com.example.util.UserRoleBadge
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Base64
import java.util.Calendar

/**
 * Deep end-to-end verification suite covering:
 * 1. Database connectivity, schema integrity, CRUD, backup/restore, outbox privacy & SupabaseConfig validation.
 * 2. Exact integer-poysha math, double-entry journal invariants, trial balance, strict funds guards & zero data impact.
 * 3. Login / logout, SecureSessionStore, honest offline AuthUiState, PIN PBKDF2 lockout, multi-user isolation & grace period.
 * 4. Personal & Family Reports math, boundary filtering, private wallet isolation, allowance dedup, CSV & BN/EN formatting.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeepVerificationTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: FinanceRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FinanceRepository(
            dao = db.financeDao(),
            ledgerDao = db.ledgerDao(),
            database = db
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun ts(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day, hour, minute, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private suspend fun assertGlobalDoubleEntryIntegrity() {
        val entries = db.ledgerDao().getAllJournalEntriesSnapshot()
        val allLines = db.ledgerDao().getAllJournalLinesSnapshot()
        assertTrue("Expected at least one journal entry", entries.isNotEmpty())
        assertTrue("Expected at least two journal lines", allLines.size >= 2)

        val linesByEntry = allLines.groupBy { it.journalEntryId }
        var globalDebit = 0L
        var globalCredit = 0L

        for (entry in entries) {
            val lines = linesByEntry[entry.id].orEmpty()
            assertTrue("Entry #${entry.id} (${entry.entryType}) must have >= 2 lines", lines.size >= 2)
            assertTrue(
                "Entry #${entry.id} (${entry.entryType}) is unbalanced",
                LedgerEngine.isBalanced(lines)
            )
            globalDebit = Money.add(globalDebit, lines.sumOf { it.debitPoysha })
            globalCredit = Money.add(globalCredit, lines.sumOf { it.creditPoysha })
        }

        assertEquals("Global trial balance mismatch: debits != credits", globalDebit, globalCredit)
        assertTrue("Global trial balance must be > 0", globalDebit > 0L)

        // Reconcile every wallet balance against journal lines + opening balance
        val accounts = db.financeDao().getAllAccountsSnapshot()
        val txs = db.financeDao().getAllTransactionsSnapshot()
        val loans = db.financeDao().getAllLoansSnapshot()
        val payments = db.financeDao().getAllLoanPaymentsSnapshot()
        val engineMap = LedgerEngine.calculateWalletBalancesPoysha(accounts, txs, loans, payments)

        for (acc in accounts) {
            val opening = Money.toPoysha(acc.initialBalance)
            val walletLines = allLines.filter { it.walletAccountId == acc.id }
            val journalNet = walletLines.fold(0L) { sum, line ->
                Money.add(sum, Money.subtract(line.debitPoysha, line.creditPoysha))
            }
            val expectedFromJournal = Money.add(opening, journalNet)
            val fromRepo = repository.calculateAccountBalancePoysha(acc.id)
            val fromEngine = engineMap[acc.id] ?: opening

            assertEquals("Repo vs Journal mismatch for wallet ${acc.name}", expectedFromJournal, fromRepo)
            assertEquals("Engine vs Journal mismatch for wallet ${acc.name}", expectedFromJournal, fromEngine)
        }
    }

    // -------------------------------------------------------------------------
    // 1. DATABASE CONNECTIVITY, INTEGRITY & SUPABASE CONFIG
    // -------------------------------------------------------------------------

    @Test
    fun roomDb_prepopulatesAll23TablesAndPassesSqliteIntegrityChecks() = runBlocking {
        AppDatabase.prepopulateDatabase(db.financeDao())
        val sqliteDb = db.openHelper.writableDatabase
        assertTrue("Database must be open", sqliteDb.isOpen)

        // Verify all 23 Room entity tables exist
        val expectedTables = listOf(
            "accounts",
            "categories",
            "transactions",
            "loans",
            "loan_payments",
            "budgets",
            "savings_goals",
            "pending_transactions",
            "journal_entries",
            "journal_lines",
            "transaction_revisions",
            "subcategories",
            "sync_outbox",
            "family_groups",
            "family_members",
            "shared_wallet_permissions",
            "allowance_requests",
            "wallet_granular_permissions",
            "permission_audit_logs",
            "money_requests",
            "family_invitations",
            "sync_cursors",
            "registered_devices"
        )
        val foundTables = mutableSetOf<String>()
        sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) {
                foundTables.add(cursor.getString(0))
            }
        }
        val missing = expectedTables.filterNot { foundTables.contains(it) }
        assertTrue("Missing Room tables: $missing", missing.isEmpty())

        // Run PRAGMA integrity_check
        sqliteDb.query("PRAGMA integrity_check").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("ok", cursor.getString(0))
        }

        // Run PRAGMA foreign_key_check
        sqliteDb.query("PRAGMA foreign_key_check").use { cursor ->
            assertEquals("Expected zero FK violations", 0, cursor.count)
        }

        // Verify default prepopulated rows
        val accounts = db.financeDao().getAllAccountsSnapshot()
        val categories = db.financeDao().getAllCategoriesSnapshot()
        assertTrue("Expected >= 4 prepopulated accounts", accounts.size >= 4)
        assertTrue("Expected prepopulated categories", categories.isNotEmpty())

        // Idempotent re-run must not duplicate accounts
        AppDatabase.prepopulateDatabase(db.financeDao())
        assertEquals(accounts.size, db.financeDao().getAllAccountsSnapshot().size)
    }

    @Test
    fun roomDb_fullCrudAndBackupSnapshotRestoreRoundTripPreservesExactPoysha() = runBlocking {
        val bankId = repository.insertAccount(
            Account(name = "EBL", nameBn = "ইবিএল", type = AccountType.BANK, initialBalance = 1234.56)
        )
        val bkashId = repository.insertAccount(
            Account(name = "bKash", nameBn = "বিকাশ", type = AccountType.BKASH, initialBalance = 50.25)
        )
        val salaryCatId = repository.insertCategory(
            Category(name = "Salary", nameBn = "বেতন", type = CategoryType.INCOME, iconName = "work", colorHex = "#2E7D32")
        )
        val foodCatId = repository.insertCategory(
            Category(name = "Food", nameBn = "খাবার", type = CategoryType.EXPENSE, iconName = "restaurant", colorHex = "#E65100")
        )
        repository.insertSubCategory(
            SubCategory(categoryId = foodCatId, name = "Groceries", nameBn = "বাজার")
        )

        assertTrue(repository.recordIncome(5000.10, bankId, salaryCatId, ts(2026, 3, 1), "Salary Mar") is TransactionOperationResult.Success)
        assertTrue(repository.recordExpense(250.35, bankId, foodCatId, ts(2026, 3, 2), "Market") is TransactionOperationResult.Success)
        assertTrue(repository.executeTransfer(bankId, bkashId, 1000.00, ts(2026, 3, 3), "Topup") is TransactionOperationResult.Success)

        val loanRes = repository.recordLoanCreation("Karim", "01711112222", LoanType.LENT, 500.00, bankId, ts(2026, 3, 4), null, "Short loan")
        assertTrue(loanRes is TransactionOperationResult.Success)
        val loanId = (loanRes as TransactionOperationResult.Success).id
        val loan = db.financeDao().getLoanById(loanId)!!
        assertTrue(repository.recordLoanPayment(loan, 200.00, bkashId, ts(2026, 3, 5), "Partial return") is TransactionOperationResult.Success)

        repository.insertBudget(Budget(categoryId = foodCatId, amount = 5000.0, monthYear = "2026-03"))
        repository.insertSavingsGoal(SavingsGoal(name = "Emergency", targetAmount = 50000.0, currentAmount = 5000.0))
        repository.insertPendingTransaction(
            PendingTransaction(
                sourceApp = "com.bKash.customerapp",
                senderTitle = "bKash",
                type = TransactionType.INCOME,
                amount = 999.99,
                dedupKey = "deep-test-pending-1",
                status = PendingTxStatus.PENDING
            )
        )

        val bankBalanceBefore = repository.calculateAccountBalancePoysha(bankId)
        val bkashBalanceBefore = repository.calculateAccountBalancePoysha(bkashId)
        val snapshot = repository.createBackupSnapshot()

        // Wipe DB via empty snapshot and verify empty state
        repository.restoreFromBackupSnapshot(
            snapshot.copy(
                accounts = emptyList(),
                categories = emptyList(),
                subCategories = emptyList(),
                transactions = emptyList(),
                loans = emptyList(),
                loanPayments = emptyList(),
                budgets = emptyList(),
                savingsGoals = emptyList(),
                pendingTransactions = emptyList(),
                journalEntries = emptyList(),
                journalLines = emptyList(),
                transactionRevisions = emptyList()
            )
        )
        assertEquals(0, db.financeDao().getAllAccountsSnapshot().size)
        assertEquals(0, db.financeDao().getAllTransactionsSnapshot().size)

        // Restore full snapshot and verify exact bit-for-bit equality
        repository.restoreFromBackupSnapshot(snapshot)
        assertEquals(snapshot.accounts.size, db.financeDao().getAllAccountsSnapshot().size)
        assertEquals(snapshot.categories.size, db.financeDao().getAllCategoriesSnapshot().size)
        assertEquals(snapshot.subCategories.size, db.ledgerDao().getAllSubCategoriesSnapshot().size)
        assertEquals(snapshot.transactions.size, db.financeDao().getAllTransactionsSnapshot().size)
        assertEquals(snapshot.loans.size, db.financeDao().getAllLoansSnapshot().size)
        assertEquals(snapshot.loanPayments.size, db.financeDao().getAllLoanPaymentsSnapshot().size)
        assertEquals(snapshot.budgets.size, db.financeDao().getAllBudgetsSnapshot().size)
        assertEquals(snapshot.savingsGoals.size, db.financeDao().getAllSavingsGoalsSnapshot().size)
        assertEquals(snapshot.pendingTransactions.size, db.financeDao().getAllPendingTransactionsSnapshot().size)
        assertEquals(snapshot.journalEntries.size, db.ledgerDao().getAllJournalEntriesSnapshot().size)
        assertEquals(snapshot.journalLines.size, db.ledgerDao().getAllJournalLinesSnapshot().size)

        assertEquals(bankBalanceBefore, repository.calculateAccountBalancePoysha(bankId))
        assertEquals(bkashBalanceBefore, repository.calculateAccountBalancePoysha(bkashId))
        assertGlobalDoubleEntryIntegrity()
    }

    @Test
    fun supabaseConfig_validatesStrictlyAndEnforcesOfflineSafeModeOnPlaceholders() {
        // Blank / placeholder / HTTP / secret keys must all be rejected
        assertFalse(SupabaseConfig.validate("", "").isConfigured)
        assertFalse(SupabaseConfig.validate("https://YOUR_SUPABASE_URL", "YOUR_SUPABASE_ANON_KEY").isConfigured)
        assertFalse(SupabaseConfig.validate("https://REPLACE_ME.supabase.co", "abc").isConfigured)
        assertFalse(SupabaseConfig.validate("https://example.supabase.co", "abc").isConfigured)
        assertFalse(SupabaseConfig.validate("https://TODO.supabase.co", "abc").isConfigured)
        assertFalse(SupabaseConfig.validate("http://proj.supabase.co", "eyJvalid").isConfigured)
        assertFalse(SupabaseConfig.validate("https://proj.supabase.co", "sb_secret_12345").isConfigured)

        // JWT carrying role=service_role must be refused
        val header = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val servicePayload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"role":"service_role","iss":"supabase"}""".toByteArray())
        val anonPayload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"role":"anon","iss":"supabase"}""".toByteArray())
        assertFalse(SupabaseConfig.validate("https://proj.supabase.co", "$header.$servicePayload.sig").isConfigured)

        // Valid HTTPS + anon JWT passes
        val ok = SupabaseConfig.validate("https://myproj123.supabase.co/", "$header.$anonPayload.sig")
        assertTrue(ok.isConfigured)
        assertEquals("https://myproj123.supabase.co", ok.url)
    }

    @Test
    fun outboxPrivacy_neverEnqueuesPendingNotificationsOrRawSms() = runBlocking {
        repository.insertPendingTransaction(
            PendingTransaction(
                sourceApp = "com.bank.sms",
                senderTitle = "DBBL",
                type = TransactionType.EXPENSE,
                amount = 1234.0,
                snippet = "SECRET OTP 999999 and raw SMS snippet",
                dedupKey = "sms-privacy-test-1"
            )
        )
        val outbox = db.ledgerDao().getAllOutboxItems().first()
        assertTrue(
            "Outbox must never contain PENDING_TRANSACTION / NOTIFICATION_SNIPPET / RAW_SMS",
            outbox.none {
                it.entityType == "PENDING_TRANSACTION" ||
                    it.entityType == "NOTIFICATION_SNIPPET" ||
                    it.entityType == "RAW_SMS"
            }
        )
    }

    // -------------------------------------------------------------------------
    // 2. EXACT POYSHA MATH, DOUBLE-ENTRY LEDGER & ZERO DATA IMPACT
    // -------------------------------------------------------------------------

    @Test
    fun moneyArithmetic_eliminatesFloatingPointDriftAndHandlesOverflow() {
        val tenPoysha = Money.toPoysha(0.10)
        val twentyPoysha = Money.toPoysha(0.20)
        assertEquals(30L, Money.add(tenPoysha, twentyPoysha))
        assertEquals("0.30", Money.formatPlainDecimal(Money.add(tenPoysha, twentyPoysha)))

        val item = Money.parseToPoysha("৳ 1,234.56")
        assertEquals(123456L, item)
        assertEquals(123456L, Money.parseToPoysha("৳ ১,২৩৪.৫৬"))
        assertEquals(123456L, Money.parseToPoysha("BDT 1,234.56"))
        assertEquals(0L, Money.toPoysha(Double.NaN))
        assertEquals(0L, Money.toPoysha(Double.POSITIVE_INFINITY))
        assertNull(Money.parseToPoysha("   "))
        assertNull(Money.parseToPoysha("not-a-number"))

        assertEquals("৳ 1,234.56", Money.formatPoysha(123456L, isBengali = false))
        assertEquals("৳ ১,২৩৪.৫৬", Money.formatPoysha(123456L, isBengali = true))
        assertEquals("-৳ 50.05", Money.formatPoysha(-5005L, isBengali = false))
        assertEquals("-৳ ৫০.০৫", Money.formatPoysha(-5005L, isBengali = true))

        // Overflow must throw rather than silently wrap
        var overflowCaught = false
        try {
            Money.add(Long.MAX_VALUE, 1L)
        } catch (_: ArithmeticException) {
            overflowCaught = true
        }
        assertTrue("Expected ArithmeticException on Long overflow", overflowCaught)
    }

    @Test
    fun doubleEntryLedger_complexLifecycleMaintainsGlobalTrialBalanceAndExactReconciliation() = runBlocking {
        val cashId = repository.insertAccount(Account(name = "Cash", nameBn = "নগদ", type = AccountType.CASH, initialBalance = 1000.25))
        val bankId = repository.insertAccount(Account(name = "City Bank", nameBn = "সিটি ব্যাংক", type = AccountType.BANK, initialBalance = 500.75))
        val mfsId = repository.insertAccount(Account(name = "Nagad", nameBn = "নগদ এমএফএস", type = AccountType.NAGAD, initialBalance = 0.0))
        val incCat = repository.insertCategory(Category(name = "Bonus", nameBn = "বোনাস", type = CategoryType.INCOME, iconName = "card_giftcard", colorHex = "#2E7D32"))
        val expCat = repository.insertCategory(Category(name = "Rent", nameBn = "ভাড়া", type = CategoryType.EXPENSE, iconName = "home", colorHex = "#C62828"))

        // Fractional incomes: 0.10 + 0.20 = 0.30 exact
        val inc1 = (repository.recordIncome(0.10, cashId, incCat, ts(2026, 4, 1), "Micro 1") as TransactionOperationResult.Success).id
        repository.recordIncome(0.20, cashId, incCat, ts(2026, 4, 1), "Micro 2")
        repository.recordIncome(10000.00, bankId, incCat, ts(2026, 4, 2), "Salary")
        repository.recordIncome(250.50, mfsId, incCat, ts(2026, 4, 2), "Freelance")

        // Expenses
        val exp1 = (repository.recordExpense(2500.40, bankId, expCat, ts(2026, 4, 3), "Rent") as TransactionOperationResult.Success).id
        repository.recordExpense(100.15, cashId, expCat, ts(2026, 4, 4), "Tea")

        // Transfers
        repository.executeTransfer(bankId, mfsId, 1500.25, ts(2026, 4, 5), "Bank->Nagad")
        repository.executeTransfer(mfsId, cashId, 300.00, ts(2026, 4, 6), "Nagad->Cash")

        // LENT loan + partial + full collection
        val lentId = (repository.recordLoanCreation("Rahim", "017", LoanType.LENT, 800.00, bankId, ts(2026, 4, 7)) as TransactionOperationResult.Success).id
        val lentLoan = db.financeDao().getLoanById(lentId)!!
        repository.recordLoanPayment(lentLoan, 300.00, cashId, ts(2026, 4, 8), "Part 1")
        assertEquals(LoanStatus.ACTIVE, db.financeDao().getLoanById(lentId)!!.status)
        repository.recordLoanPayment(db.financeDao().getLoanById(lentId)!!, 500.00, bankId, ts(2026, 4, 9), "Final")
        assertEquals(LoanStatus.SETTLED, db.financeDao().getLoanById(lentId)!!.status)

        // BORROWED loan + partial repayment
        val borrowedId = (repository.recordLoanCreation("Sadia", "018", LoanType.BORROWED, 1200.00, bankId, ts(2026, 4, 10)) as TransactionOperationResult.Success).id
        repository.recordLoanPayment(db.financeDao().getLoanById(borrowedId)!!, 450.50, bankId, ts(2026, 4, 11), "Repay 1")
        assertEquals(LoanStatus.ACTIVE, db.financeDao().getLoanById(borrowedId)!!.status)

        // Edit expense: change amount 2500.40 -> 2600.60 and move to same bank
        val oldExp = db.financeDao().getTransactionById(exp1)!!
        assertTrue(repository.updateTransactionWithValidation(oldExp.copy(amount = 2600.60), "Corrected bill") is TransactionOperationResult.Success)

        // Delete micro income (0.10)
        repository.deleteTransactionById(inc1, "Duplicate entry")

        // Verify immutable audit revisions & reversal journals exist
        val revisions = db.ledgerDao().getAllRevisionsSnapshot()
        assertTrue(revisions.any { it.transactionId == exp1 && it.action == "EDIT" && it.journalReversalEntryId != null })
        assertTrue(revisions.any { it.transactionId == inc1 && it.action == "DELETE" && it.journalReversalEntryId != null })
        val reversals = db.ledgerDao().getAllJournalEntriesSnapshot().filter { it.entryType == JournalEntryType.REVERSAL }
        assertEquals(2, reversals.size)

        // Hand-calculated exact expected balances in poysha:
        // Cash: 100025 + 10 + 20 - 10015 + 30000 + 30000 - 10 (deleted) = 150030
        // Bank: 50075 + 1000000 - 260060 - 150025 - 80000 + 50000 + 120000 - 45050 = 684940
        // Nagad: 0 + 25050 + 150025 - 30000 = 145075
        assertEquals(150030L, repository.calculateAccountBalancePoysha(cashId))
        assertEquals(684940L, repository.calculateAccountBalancePoysha(bankId))
        assertEquals(145075L, repository.calculateAccountBalancePoysha(mfsId))

        assertGlobalDoubleEntryIntegrity()
    }

    @Test
    fun strictFundsGuard_blocksInvalidOpsWithoutCorruptingDbOrJournals() = runBlocking {
        val accA = repository.insertAccount(Account(name = "A", type = AccountType.CASH, initialBalance = 100.0))
        val accB = repository.insertAccount(Account(name = "B", type = AccountType.BANK, initialBalance = 0.0))

        // Invalid amounts & dates & same-account transfer
        assertTrue(repository.recordIncome(0.0, accA, null, ts(2026, 5, 1), "zero") is TransactionOperationResult.Error)
        assertTrue(repository.recordExpense(-5.0, accA, null, ts(2026, 5, 1), "neg") is TransactionOperationResult.Error)
        assertTrue(repository.recordIncome(10.0, accA, null, 0L, "nodate") is TransactionOperationResult.Error)
        assertTrue(repository.executeTransfer(accA, accA, 10.0, ts(2026, 5, 1), "self") is TransactionOperationResult.Error)

        // Insufficient funds guards
        assertTrue(repository.recordExpense(100.01, accA, null, ts(2026, 5, 1), "too much") is TransactionOperationResult.InsufficientFunds)
        assertTrue(repository.executeTransfer(accA, accB, 100.01, ts(2026, 5, 1), "too much") is TransactionOperationResult.InsufficientFunds)
        assertTrue(repository.recordLoanCreation("X", "", LoanType.LENT, 100.01, accA, ts(2026, 5, 1)) is TransactionOperationResult.InsufficientFunds)

        // Overpayment & insufficient-funds repayment on borrowed loan
        val loanId = (repository.recordLoanCreation("Y", "", LoanType.BORROWED, 200.0, accB, ts(2026, 5, 1)) as TransactionOperationResult.Success).id
        val loan = db.financeDao().getLoanById(loanId)!!
        assertTrue(repository.recordLoanPayment(loan, 200.01, accB, ts(2026, 5, 2), "overpay") is TransactionOperationResult.Error)
        assertTrue(repository.recordLoanPayment(loan, 150.0, accA, ts(2026, 5, 2), "no funds") is TransactionOperationResult.InsufficientFunds)

        // Pending notification never changes balance
        repository.insertPendingTransaction(
            PendingTransaction(
                sourceApp = "bKash",
                senderTitle = "bKash",
                type = TransactionType.INCOME,
                amount = 50000.0,
                matchedAccountId = accA,
                dedupKey = "pending-isolated-1",
                status = PendingTxStatus.PENDING
            )
        )

        assertEquals(10000L, repository.calculateAccountBalancePoysha(accA))
        assertEquals(20000L, repository.calculateAccountBalancePoysha(accB))
        assertEquals(0, db.financeDao().getAllTransactionsSnapshot().size)
        assertGlobalDoubleEntryIntegrity()
    }

    @Test
    fun zeroDataImpact_themeProfileLanguageIconChangesPreserveAllFinancials() = runBlocking {
        val accId = repository.insertAccount(Account(name = "DBBL", type = AccountType.BANK, initialBalance = 500.0))
        repository.recordIncome(2500.75, accId, null, ts(2026, 6, 1), "Salary")
        repository.recordExpense(300.25, accId, null, ts(2026, 6, 2), "Bills")

        val balanceBefore = repository.calculateAccountBalancePoysha(accId)
        val txBefore = db.financeDao().getAllTransactionsSnapshot()
        val totalsBefore = LedgerEngine.calculatePeriodTotalsPoysha(txBefore)
        val journalCountBefore = db.ledgerDao().getAllJournalEntriesSnapshot().size

        // Mutate Theme Studio, Admin Lock, Card Style, Profile, Language, and App Icon
        val themeManager = ThemeStudioManager(DynamicThemeStore(context))
        themeManager.switchUser("user_zero_impact")
        themeManager.applyUserTheme(ThemeConfig(accent = ThemeAccent.PINK, cardStyle = CardMaterialStyle.HOLOGRAPHIC))
        themeManager.setAccountCardStyle(accId, CardMaterialStyle.WATER_GLASS)
        themeManager.setAdminDefaultTheme(ThemeConfig(accent = ThemeAccent.BLUE, cardStyle = CardMaterialStyle.METALLIC))
        themeManager.setGlobalThemeLock(true)
        themeManager.setGlobalThemeLock(false)

        val profileManager = UserProfileManager(UserProfileStore(context))
        profileManager.switchUser("user_zero_impact", role = UserRoleBadge.ADMIN)
        profileManager.updateProfile("Test User", "testuser", "test@example.com", "+8801700000000")

        ThemePreferenceManager.setLanguage(context, AppLanguage.BN, "user_zero_impact")
        ThemePreferenceManager.setLanguage(context, AppLanguage.EN, "user_zero_impact")

        val iconManager = AppIconBrandingManager(AppIconBrandingStore(context))
        iconManager.saveIconPreset(AppIconPreset.LUXURY_GOLD)
        iconManager.resetToDefault()

        val txAfter = db.financeDao().getAllTransactionsSnapshot()
        assertEquals(balanceBefore, repository.calculateAccountBalancePoysha(accId))
        assertEquals(txBefore.size, txAfter.size)
        assertEquals(totalsBefore, LedgerEngine.calculatePeriodTotalsPoysha(txAfter))
        assertEquals(journalCountBefore, db.ledgerDao().getAllJournalEntriesSnapshot().size)
    }

    // -------------------------------------------------------------------------
    // 3. LOGIN, LOGOUT, SESSION, BIOMETRIC & MULTI-USER ISOLATION
    // -------------------------------------------------------------------------

    @Test
    fun secureSessionStore_saveLoadExpiryLogoutAndNoPlaintextLeak() {
        val store = SecureSessionStore(context)
        store.clearSession()

        val deviceIdBefore = store.getOrCreateDeviceId()
        assertTrue(deviceIdBefore.startsWith("fm-"))

        val nowSec = 1_700_000_000L
        val session = CloudSession(
            accessToken = "super-secret-access-token-xyz",
            refreshToken = "super-secret-refresh-token-abc",
            userId = "uid-123",
            phoneMasked = "+88017****78",
            expiresAtEpochSec = nowSec + 100L
        )
        assertFalse(session.isExpired(nowEpochSec = nowSec, skewSec = 30L))
        assertTrue("Expected expiry within 30s skew", session.isExpired(nowEpochSec = nowSec + 70L, skewSec = 30L))
        assertTrue(session.isExpired(nowEpochSec = nowSec + 101L, skewSec = 30L))

        store.saveSession(session)
        assertEquals("uid-123", store.loadSession()?.userId)

        // Ensure raw SharedPreferences never stores plaintext tokens
        val rawPrefs = context.getSharedPreferences("finance_manager_auth_vault", Context.MODE_PRIVATE)
        val dump = rawPrefs.all.values.joinToString("|")
        assertFalse("Plaintext accessToken leaked!", dump.contains("super-secret-access-token-xyz"))
        assertFalse("Plaintext refreshToken leaked!", dump.contains("super-secret-refresh-token-abc"))

        // Logout clears session while keeping app-scoped device UUID
        store.clearSession()
        assertNull(store.loadSession())
        assertEquals(deviceIdBefore, store.getOrCreateDeviceId())
    }

    @Test
    fun phoneAuthManager_neverFakesLoginWhenSupabaseUnconfigured() = runBlocking {
        val store = SecureSessionStore(context)
        store.clearSession()
        val manager = PhoneAuthManager(store)

        if (!SupabaseConfig.isConfigured) {
            assertTrue(
                "Must be NotConfigured when Supabase secrets are missing",
                manager.authState.value is AuthUiState.NotConfigured
            )
            assertTrue(manager.sendOtp("+8801712345678").isFailure)
            assertTrue(manager.verifyOtp("+8801712345678", "123456").isFailure)
            assertTrue(manager.signInWithEmail("user@example.com", "password123").isFailure)
            assertNull(manager.getCurrentSession())
        }
    }

    @Test
    fun biometricPinLifecycle_validatesLockoutAt5AttemptsAndClearsCleanly() {
        BiometricAuthManager.clearPin(context)
        assertEquals(PinVerifyResult.NotConfigured, BiometricAuthManager.verifyPin(context, "1234"))

        // Invalid PIN formats rejected
        assertFalse(BiometricAuthManager.setPin(context, "12"))
        assertFalse(BiometricAuthManager.setPin(context, "12ab"))
        assertFalse(BiometricAuthManager.setPin(context, "123456789"))

        // Valid 6-digit PIN accepted
        assertTrue(BiometricAuthManager.setPin(context, "246810"))
        assertTrue(BiometricAuthManager.isPinEnabled(context))

        val baseTime = 1_000_000L
        assertEquals(PinVerifyResult.Invalid(4), BiometricAuthManager.verifyPin(context, "000000", baseTime))
        assertEquals(PinVerifyResult.Invalid(3), BiometricAuthManager.verifyPin(context, "000000", baseTime + 100))
        assertEquals(PinVerifyResult.Invalid(2), BiometricAuthManager.verifyPin(context, "000000", baseTime + 200))
        assertEquals(PinVerifyResult.Invalid(1), BiometricAuthManager.verifyPin(context, "000000", baseTime + 300))

        // 5th failure triggers 30s lockout
        val lockout = BiometricAuthManager.verifyPin(context, "000000", baseTime + 400)
        assertTrue(lockout is PinVerifyResult.LockedOut)

        // Even correct PIN is blocked during lockout window
        assertTrue(BiometricAuthManager.verifyPin(context, "246810", baseTime + 10_000) is PinVerifyResult.LockedOut)

        // After 30s lockout expires, correct PIN succeeds
        assertEquals(PinVerifyResult.Success, BiometricAuthManager.verifyPin(context, "246810", baseTime + 30_500))

        BiometricAuthManager.clearPin(context)
        assertFalse(BiometricAuthManager.isPinEnabled(context))
        assertEquals(PinVerifyResult.NotConfigured, BiometricAuthManager.verifyPin(context, "246810"))
    }

    @Test
    fun multiUserLoginLogoutCycle_isolatesEverythingAndEnforcesExactGraceBoundary() {
        val sessionStore = SecureSessionStore(context)
        val themeManager = ThemeStudioManager(DynamicThemeStore(context))
        val profileManager = UserProfileManager(UserProfileStore(context))
        themeManager.resetAllToDefault()

        // User A logs in
        sessionStore.saveSession(CloudSession("tok-a", "ref-a", "user_alpha", "+88017****01", (System.currentTimeMillis() / 1000L) + 3600))
        assertEquals(LaunchDestination.DASHBOARD, LaunchFlowController.resolveDestination(hasValidSession = true, biometricEnabled = false))
        assertEquals(LaunchDestination.BIOMETRIC_LOCK, LaunchFlowController.resolveDestination(hasValidSession = true, biometricEnabled = true))

        themeManager.switchUser("user_alpha")
        themeManager.applyUserTheme(ThemeConfig(accent = ThemeAccent.EMERALD, cardStyle = CardMaterialStyle.WATER_GLASS))
        themeManager.setAccountCardStyle(42L, CardMaterialStyle.EMBOSSED_3D)
        profileManager.switchUser("user_alpha", role = UserRoleBadge.FAMILY)
        profileManager.updateProfile("Alpha User", "alpha", "alpha@mail.com", "+8801700000001")
        ThemePreferenceManager.setLanguage(context, AppLanguage.BN, "user_alpha")

        // User A logs out
        sessionStore.clearSession()
        assertEquals(LaunchDestination.LOGIN, LaunchFlowController.resolveDestination(hasValidSession = sessionStore.loadSession() != null, biometricEnabled = true))

        // User B logs in
        sessionStore.saveSession(CloudSession("tok-b", "ref-b", "user_beta", "+88018****02", (System.currentTimeMillis() / 1000L) + 3600))
        themeManager.switchUser("user_beta")
        assertNull(themeManager.userPrefs.value.accountCardStyles[42L])
        themeManager.applyUserTheme(ThemeConfig(accent = ThemeAccent.ORANGE, cardStyle = CardMaterialStyle.CARBON_FIBER))
        profileManager.switchUser("user_beta", role = UserRoleBadge.ADMIN)
        profileManager.updateProfile("Beta Admin", "beta", "beta@mail.com", "+8801800000002")
        ThemePreferenceManager.setLanguage(context, AppLanguage.EN, "user_beta")

        // Admin toggles Global Lock on then off
        themeManager.setAdminDefaultTheme(ThemeConfig(cardStyle = CardMaterialStyle.FROSTED_BENTO))
        themeManager.setGlobalThemeLock(true)
        assertEquals(CardMaterialStyle.FROSTED_BENTO, themeManager.resolvedTheme.value.effectiveCardStyle)
        themeManager.setGlobalThemeLock(false)
        assertEquals(CardMaterialStyle.CARBON_FIBER, themeManager.resolvedTheme.value.effectiveCardStyle)

        // Switch back to User A -> exact preferences preserved
        sessionStore.clearSession()
        themeManager.switchUser("user_alpha")
        profileManager.switchUser("user_alpha", role = UserRoleBadge.FAMILY)
        assertEquals(CardMaterialStyle.WATER_GLASS, themeManager.resolvedTheme.value.effectiveCardStyle)
        assertEquals(CardMaterialStyle.EMBOSSED_3D, themeManager.resolveForAccount(42L).effectiveCardStyle)
        assertEquals("Alpha User", profileManager.profile.value.fullName)
        assertEquals(AppLanguage.BN, ThemePreferenceManager.getLanguage(context, "user_alpha"))
        assertNotEquals(
            ThemePreferenceManager.getLanguage(context, "user_alpha"),
            ThemePreferenceManager.getLanguage(context, "user_beta")
        )

        // BackgroundGraceTracker exact 30,000ms boundary
        val tracker = BackgroundGraceTracker(gracePeriodMs = 30_000L)
        tracker.onBackgrounded(10_000L)
        assertFalse(tracker.shouldRelockOnResume(39_999L, isLockConfigured = true))
        tracker.onBackgrounded(10_000L)
        assertTrue(tracker.shouldRelockOnResume(40_000L, isLockConfigured = true))
    }

    // -------------------------------------------------------------------------
    // 4. REPORTS, FAMILY ANALYTICS & LOCALIZED FORMATTING MATH
    // -------------------------------------------------------------------------

    @Test
    fun periodTotalsReport_respectsExactBoundariesAndExcludesTransfersAndLoans() {
        val start = ts(2026, 7, 1, 0, 0)
        val end = ts(2026, 7, 31, 23, 59)

        val txs = listOf(
            Transaction(id = 1, type = TransactionType.INCOME, amount = 999.0, accountId = 1, date = start - 1L), // before
            Transaction(id = 2, type = TransactionType.INCOME, amount = 1000.10, accountId = 1, date = start), // exact start
            Transaction(id = 3, type = TransactionType.INCOME, amount = 500.20, accountId = 1, date = end), // exact end
            Transaction(id = 4, type = TransactionType.EXPENSE, amount = 250.05, accountId = 1, date = ts(2026, 7, 15)),
            Transaction(id = 5, type = TransactionType.TRANSFER, amount = 400.00, accountId = 1, toAccountId = 2, date = ts(2026, 7, 16)),
            Transaction(id = 6, type = TransactionType.INCOME, amount = 300.00, accountId = 1, date = ts(2026, 7, 17), isLoanRelated = true),
            Transaction(id = 7, type = TransactionType.EXPENSE, amount = 888.0, accountId = 1, date = end + 1L) // after
        )

        val totals = LedgerEngine.calculatePeriodTotalsPoysha(txs, start, end)
        assertEquals(150030L, totals.incomePoysha)
        assertEquals(25005L, totals.expensePoysha)
        assertEquals(40000L, totals.transferVolumePoysha)
        assertEquals(125025L, totals.netSavingsPoysha)
    }

    @Test
    fun familyReportCalculator_enforcesPrivateIsolationTransferExclusionAllowanceDedupAndCsv() {
        val now = ts(2026, 8, 15, 12, 0)
        val group = FamilyGroup(id = 1, name = "Rahman Family")
        val dad = FamilyMember(id = 10, familyGroupId = 1, displayName = "Dad", role = FamilyRole.OWNER)
        val mom = FamilyMember(id = 11, familyGroupId = 1, displayName = "Mom", role = FamilyRole.MEMBER)

        val sharedWallet = Account(id = 1, name = "Family Pool", nameBn = "ফ্যামিলি পুল", type = AccountType.BANK, ownershipMode = WalletOwnershipMode.SHARED)
        val privateWallet = Account(id = 2, name = "Secret Vault", nameBn = "গোপন ভল্ট", type = AccountType.CASH, ownershipMode = WalletOwnershipMode.PRIVATE)
        val foodCat = Category(id = 5, name = "Groceries", nameBn = "বাজার", type = CategoryType.EXPENSE, iconName = "shopping_cart", colorHex = "#2E7D32")

        val sharedIncTx = Transaction(id = 101, type = TransactionType.INCOME, amount = 5000.00, accountId = 1, date = ts(2026, 8, 5))
        val sharedExpTx = Transaction(id = 102, type = TransactionType.EXPENSE, amount = 1200.50, accountId = 1, categoryId = 5, date = ts(2026, 8, 6))
        val transferTx = Transaction(id = 103, type = TransactionType.TRANSFER, amount = 700.00, accountId = 1, toAccountId = 2, date = ts(2026, 8, 7))
        val privateIncTx = Transaction(id = 104, type = TransactionType.INCOME, amount = 99999.00, accountId = 2, date = ts(2026, 8, 8))
        val lastMonthExpTx = Transaction(id = 105, type = TransactionType.EXPENSE, amount = 300.00, accountId = 1, categoryId = 5, date = ts(2026, 7, 20))

        val details = listOf(
            TransactionDetail(sharedIncTx, sharedWallet, null, null),
            TransactionDetail(sharedExpTx, sharedWallet, null, foodCat),
            TransactionDetail(transferTx, sharedWallet, privateWallet, null),
            TransactionDetail(privateIncTx, privateWallet, null, null),
            TransactionDetail(lastMonthExpTx, sharedWallet, null, foodCat)
        )

        val allowances = listOf(
            // Linked to sharedExpTx -> MUST NOT be double-counted in outflow
            AllowanceRequest(id = 1, familyGroupId = 1, fromMemberId = 10, toMemberId = 11, amountPoysha = 120050L, status = AllowanceRequestStatus.APPROVED, postedTransactionId = 102, resolvedAt = ts(2026, 8, 6)),
            // Unlinked approved allowance -> MUST count once in outflow
            AllowanceRequest(id = 2, familyGroupId = 1, fromMemberId = 10, toMemberId = 11, amountPoysha = 50000L, status = AllowanceRequestStatus.APPROVED, resolvedAt = ts(2026, 8, 9)),
            // Pending allowance -> ignored
            AllowanceRequest(id = 3, familyGroupId = 1, fromMemberId = 10, toMemberId = 11, amountPoysha = 90000L, status = AllowanceRequestStatus.PENDING, createdAt = ts(2026, 8, 10))
        )

        val requests = listOf(
            MoneyRequest(id = 1, familyGroupId = 1, requesterMemberId = 11, payerMemberId = 10, requestedAmountPoysha = 100000L, approvedAmountPoysha = 60000L, remainingAmountPoysha = 40000L, status = MoneyRequestStatus.PARTIALLY_APPROVED, resolvedAt = ts(2026, 8, 11)),
            MoneyRequest(id = 2, familyGroupId = 1, requesterMemberId = 11, payerMemberId = 10, requestedAmountPoysha = 50000L, approvedAmountPoysha = 0L, status = MoneyRequestStatus.REJECTED, resolvedAt = ts(2026, 8, 12))
        )

        val summary = FamilyReportCalculator.compute(
            accounts = listOf(sharedWallet, privateWallet),
            accountBalances = mapOf(1L to 3099.50, 2L to 99999.00),
            transactionDetails = details,
            allowances = allowances,
            moneyRequests = requests,
            members = listOf(dad, mom),
            activeGroupId = group.id,
            period = FamilyReportPeriod.THIS_MONTH,
            isBn = false,
            nowMillis = now
        )

        assertEquals(1, summary.sharedWalletCount)
        assertEquals(1, summary.privateWalletCount)
        assertEquals(500000L, summary.totalInflowPoysha)
        assertEquals(170050L, summary.totalOutflowPoysha) // 1200.50 + 500.00 unlinked allowance
        assertEquals(329950L, summary.netFlowPoysha)
        assertEquals(70000L, summary.totalTransferVolumePoysha)
        assertEquals(170050L, summary.totalAllowanceAcceptedPoysha)
        assertEquals(60000L, summary.totalApprovedRequestsPoysha)
        assertTrue(summary.walletBreakdown.none { it.walletId == privateWallet.id })
        assertTrue(FamilyReportCalculator.filterHistory(summary.historyEntries, FamilyFlowFilter.INFLOW).all { it.kind == FamilyFlowKind.INFLOW })

        val csv = FamilyReportCalculator.buildCsv(group.name, FamilyReportPeriod.THIS_MONTH, summary, summary.historyEntries)
        assertTrue(csv.contains("Total Inflow (BDT),5000.00"))
        assertTrue(csv.contains("Total Outflow (BDT),1700.50"))
        assertTrue(csv.contains("Net Flow (BDT),3299.50"))

        // Last month period should isolate lastMonthExpTx only
        val lastMonth = FamilyReportCalculator.compute(
            accounts = listOf(sharedWallet, privateWallet),
            accountBalances = mapOf(1L to 3099.50),
            transactionDetails = details,
            allowances = allowances,
            moneyRequests = requests,
            members = listOf(dad, mom),
            activeGroupId = group.id,
            period = FamilyReportPeriod.LAST_MONTH,
            isBn = false,
            nowMillis = now
        )
        assertEquals(0L, lastMonth.totalInflowPoysha)
        assertEquals(30000L, lastMonth.totalOutflowPoysha)
    }

    @Test
    fun currencyFormatter_enBnConsistencyAndStrictDateValidation() {
        assertEquals("৳ 1,234.50", CurrencyFormatter.format(1234.5, isBengali = false))
        assertEquals("৳ ১,২৩৪.৫০", CurrencyFormatter.format(1234.5, isBengali = true))
        assertEquals("-৳ ৫০০.০০", CurrencyFormatter.format(-500.0, isBengali = true))
        assertEquals("৳ ১,২৩৪", CurrencyFormatter.formatCompact(1234.9, isBengali = true))
        assertEquals("0123456789", CurrencyFormatter.toEnglishDigits(CurrencyFormatter.toBengaliDigits("0123456789")))

        assertNotNull(CurrencyFormatter.parseDateDMY("28/02/2026"))
        assertNotNull(CurrencyFormatter.parseDateDMY("২৮/০২/২০২৬"))
        assertNull("31 Feb must be rejected", CurrencyFormatter.parseDateDMY("31/02/2026"))
        assertEquals("জানুয়ারি ২০২৬", CurrencyFormatter.formatMonthYear("2026-01", isBengali = true))
        assertEquals("January 2026", CurrencyFormatter.formatMonthYear("2026-01", isBengali = false))
    }
}
