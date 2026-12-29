package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.JournalEntryType
import com.example.data.model.Loan
import com.example.data.model.LoanStatus
import com.example.data.model.LoanType
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import com.example.data.repository.TransactionOperationResult
import com.example.domain.LedgerEngine
import com.example.domain.Money
import com.example.security.BackupResult
import com.example.security.EncryptedBackupManager
import com.example.util.BankMessageParser
import com.example.util.BiometricAuthManager
import com.example.util.CurrencyFormatter
import com.example.util.PinVerifyResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * Phase 2 Individual Feature Testing & Regression Suite.
 * Covers Modules A–H and exact requested financial calculation scenarios.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase2FeatureTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: FinanceRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = FinanceRepository(
            dao = db.financeDao(),
            ledgerDao = db.ledgerDao(),
            database = db
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun ts(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            set(year, month - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    // =========================================================================
    // EXACT FINANCIAL CALCULATION SCENARIOS (Section 3)
    // =========================================================================

    @Test
    fun `scenario 1 to 10 exact financial calculations end to end`() = runBlocking {
        val now = ts(2026, 12, 29)
        // 1. Initial balance: 0
        val walletA = repo.insertAccount(
            Account(name = "City Bank", nameBn = "সিটি ব্যাংক", type = AccountType.BANK, initialBalance = 0.0)
        )
        val walletB = repo.insertAccount(
            Account(name = "bKash Personal", nameBn = "বিকাশ", type = AccountType.BKASH, initialBalance = 0.0)
        )
        assertEquals(0L, repo.calculateAccountBalancePoysha(walletA))
        assertEquals(0L, repo.calculateAccountBalancePoysha(walletB))

        val salaryCat = repo.insertCategory(
            Category(name = "Salary", nameBn = "বেতন", type = CategoryType.INCOME, iconName = "work", colorHex = "#0F5132")
        )
        val foodCat = repo.insertCategory(
            Category(name = "Food", nameBn = "খাবার", type = CategoryType.EXPENSE, iconName = "restaurant", colorHex = "#E65100")
        )

        // 2. Add income: ৳10,000
        val incRes = repo.recordIncome(10_000.0, walletA, salaryCat, now, "Salary")
        assertTrue(incRes is TransactionOperationResult.Success)

        // 3. Add expense: ৳2,000
        val expRes = repo.recordExpense(2_000.0, walletA, foodCat, now, "Groceries")
        assertTrue(expRes is TransactionOperationResult.Success)

        // 4. Expected balance: ৳8,000
        assertEquals(800_000L, repo.calculateAccountBalancePoysha(walletA))

        // 5. Transfer ৳3,000 between two wallets
        val trfRes = repo.executeTransfer(walletA, walletB, 3_000.0, now, "Bank to bKash")
        assertTrue(trfRes is TransactionOperationResult.Success)

        // 6. Verify sender decreases and receiver increases by ৳3,000
        assertEquals(500_000L, repo.calculateAccountBalancePoysha(walletA))
        assertEquals(300_000L, repo.calculateAccountBalancePoysha(walletB))

        // 7. Verify transfer does not count as income or expense
        val txsAfterTransfer = db.financeDao().getAllTransactionsSnapshot()
        val totals = LedgerEngine.calculatePeriodTotalsPoysha(txsAfterTransfer)
        assertEquals(1_000_000L, totals.incomePoysha)
        assertEquals(200_000L, totals.expensePoysha)
        assertEquals(800_000L, totals.netSavingsPoysha)
        assertEquals(300_000L, totals.transferVolumePoysha)

        // 8. Add a loan of ৳5,000 (LENT from Wallet A which has ৳5,000)
        val loanRes = repo.recordLoanCreation(
            personName = "Rahim",
            phone = "01711000000",
            type = LoanType.LENT,
            principalAmount = 5_000.0,
            accountId = walletA,
            date = now,
            note = "Emergency loan"
        )
        assertTrue(loanRes is TransactionOperationResult.Success)
        val loanId = (loanRes as TransactionOperationResult.Success).id
        assertEquals(0L, repo.calculateAccountBalancePoysha(walletA))

        // 9. Record partial repayment of ৳2,000 into Wallet B
        val loan = db.financeDao().getLoanById(loanId)!!
        val pmtRes = repo.recordLoanPayment(loan, 2_000.0, walletB, now, "1st installment")
        assertTrue(pmtRes is TransactionOperationResult.Success)

        // 10. Verify remaining principal is ৳3,000 and wallet B increased by ৳2,000
        val updatedLoan = db.financeDao().getLoanById(loanId)!!
        assertEquals(3_000.0, updatedLoan.remainingAmount, 0.0)
        assertEquals(LoanStatus.ACTIVE, updatedLoan.status)
        assertEquals(500_000L, repo.calculateAccountBalancePoysha(walletB))

        // Loan principal & repayment MUST NOT alter income or expense
        val totalsAfterLoan = LedgerEngine.calculatePeriodTotalsPoysha(db.financeDao().getAllTransactionsSnapshot())
        assertEquals(1_000_000L, totalsAfterLoan.incomePoysha)
        assertEquals(200_000L, totalsAfterLoan.expensePoysha)

        // Every single journal entry must balance
        val allEntries = db.ledgerDao().getAllJournalEntriesSnapshot()
        assertTrue(allEntries.isNotEmpty())
        for (entry in allEntries) {
            val lines = db.ledgerDao().getLinesForEntry(entry.id)
            assertTrue("Journal entry ${entry.id} unbalanced", LedgerEngine.isBalanced(lines))
        }
    }

    // =========================================================================
    // MODULE B: Wallets (Multiple accounts, category totals, archive)
    // =========================================================================

    @Test
    fun `wallet management supports all requested providers multiple accounts and archive preserving history`() = runBlocking {
        val now = ts(2026, 12, 29)
        val cash = repo.insertAccount(Account(name = "Cash", nameBn = "ক্যাশ", type = AccountType.CASH, initialBalance = 1000.0))
        val ebl = repo.insertAccount(Account(name = "Eastern Bank", nameBn = "ইস্টার্ন ব্যাংক", type = AccountType.BANK, initialBalance = 5000.0, last4Digits = "1111"))
        val pubali = repo.insertAccount(Account(name = "Pubali Bank", nameBn = "পুবালী ব্যাংক", type = AccountType.BANK, initialBalance = 3000.0, last4Digits = "2222"))
        val nrbc = repo.insertAccount(Account(name = "NRBC Bank", nameBn = "এনআরবিসি ব্যাংক", type = AccountType.BANK, initialBalance = 2000.0, last4Digits = "3333"))
        val city = repo.insertAccount(Account(name = "City Bank", nameBn = "সিটি ব্যাংক", type = AccountType.BANK, initialBalance = 4000.0, last4Digits = "4444"))
        val bkash1 = repo.insertAccount(Account(name = "bKash Personal", nameBn = "বিকাশ ১", type = AccountType.BKASH, initialBalance = 1500.0, last4Digits = "5555"))
        val bkash2 = repo.insertAccount(Account(name = "bKash Business", nameBn = "বিকাশ ২", type = AccountType.BKASH, initialBalance = 2500.0, last4Digits = "6666"))
        val nagad = repo.insertAccount(Account(name = "Nagad", nameBn = "নগদ", type = AccountType.NAGAD, initialBalance = 1200.0))
        val rocket = repo.insertAccount(Account(name = "Rocket", nameBn = "রকেট", type = AccountType.OTHER, initialBalance = 800.0))
        val binance = repo.insertAccount(Account(name = "Binance", nameBn = "বাইনান্স", type = AccountType.OTHER, initialBalance = 2000.0))
        val bybit = repo.insertAccount(Account(name = "Bybit", nameBn = "বাইবিট", type = AccountType.OTHER, initialBalance = 1000.0))

        val accounts = repo.allAccounts.first()
        assertEquals(11, accounts.size)

        val balancesPoysha = LedgerEngine.calculateWalletBalancesPoysha(accounts, emptyList(), emptyList(), emptyList())
        val bankTotal = accounts.filter { it.type == AccountType.BANK }.fold(0L) { a, w -> Money.add(a, balancesPoysha[w.id] ?: 0L) }
        val bkashTotal = accounts.filter { it.type == AccountType.BKASH }.fold(0L) { a, w -> Money.add(a, balancesPoysha[w.id] ?: 0L) }
        val otherTotal = accounts.filter { it.type == AccountType.OTHER }.fold(0L) { a, w -> Money.add(a, balancesPoysha[w.id] ?: 0L) }

        assertEquals(1_400_000L, bankTotal)  // 5000+3000+2000+4000 = ৳14,000
        assertEquals(400_000L, bkashTotal)   // 1500+2500 = ৳4,000
        assertEquals(380_000L, otherTotal)   // 800+2000+1000 = ৳3,800

        // Record history on EBL and archive it
        repo.recordIncome(500.0, ebl, null, now, "Interest")
        assertEquals(1, repo.countLinkedRecordsForAccount(ebl))

        val eblAccount = db.financeDao().getAccountById(ebl)!!
        repo.archiveAccount(eblAccount)

        // Archived account disappears from active list, while history & ledger stay intact
        val activeAfter = repo.allAccounts.first()
        assertEquals(10, activeAfter.size)
        assertFalse(activeAfter.any { it.id == ebl })
        assertEquals(1, db.financeDao().getAllTransactionsSnapshot().size)
        assertEquals(1, db.ledgerDao().getAllJournalEntriesSnapshot().size)

        // Avoid unused variable warning
        assertTrue(listOf(cash, pubali, nrbc, city, bkash1, bkash2, nagad, rocket, binance, bybit).all { it > 0L })
    }

    // =========================================================================
    // MODULE C: Transactions (Edit revision + reversal, validation, transfer guard)
    // =========================================================================

    @Test
    fun `transaction edit creates revision and reversal journal and rejects invalid transfer edits`() = runBlocking {
        val now = ts(2026, 12, 29)
        val walletA = repo.insertAccount(Account(name = "Wallet A", nameBn = "ওয়ালেট এ", type = AccountType.CASH, initialBalance = 5_000.0))
        val walletB = repo.insertAccount(Account(name = "Wallet B", nameBn = "ওয়ালেট বি", type = AccountType.BANK, initialBalance = 1_000.0))

        val expRes = repo.recordExpense(2_000.0, walletA, null, now, "Initial rent")
        assertTrue(expRes is TransactionOperationResult.Success)
        val txId = (expRes as TransactionOperationResult.Success).id
        val original = db.financeDao().getTransactionById(txId)!!
        assertEquals(300_000L, repo.calculateAccountBalancePoysha(walletA))

        // Editing own expense from 2,000 to 3,500 must succeed (available = 3,000 + 2,000 = 5,000)
        val editRes = repo.updateTransactionWithValidation(
            original.copy(amount = 3_500.0, note = "Updated rent"),
            reason = "Corrected rent"
        )
        assertTrue(editRes is TransactionOperationResult.Success)
        assertEquals(150_000L, repo.calculateAccountBalancePoysha(walletA))

        val revisions = db.ledgerDao().getAllRevisionsSnapshot()
        assertEquals(1, revisions.size)
        assertEquals("EDIT", revisions.first().action)
        assertEquals(200_000L, revisions.first().previousAmountPoysha)
        assertEquals(350_000L, revisions.first().newAmountPoysha)
        assertNotNull(revisions.first().journalReversalEntryId)

        val entries = db.ledgerDao().getAllJournalEntriesSnapshot()
        assertTrue(entries.any { it.entryType == JournalEntryType.REVERSAL })

        // Reject invalid amount, negative amount, zero/negative date, and same-account transfer
        assertTrue(repo.recordIncome(0.0, walletA, null, now, "") is TransactionOperationResult.Error)
        assertTrue(repo.recordExpense(-100.0, walletA, null, now, "") is TransactionOperationResult.Error)
        assertTrue(repo.recordIncome(100.0, walletA, null, 0L, "") is TransactionOperationResult.Error)
        assertTrue(repo.executeTransfer(walletA, walletA, 100.0, now, "") is TransactionOperationResult.Error)

        val transferRes = repo.executeTransfer(walletA, walletB, 500.0, now, "Valid transfer")
        val transferId = (transferRes as TransactionOperationResult.Success).id
        val transferTx = db.financeDao().getTransactionById(transferId)!!
        assertTrue(repo.updateTransactionWithValidation(transferTx.copy(toAccountId = null)) is TransactionOperationResult.Error)
        assertTrue(repo.updateTransactionWithValidation(transferTx.copy(toAccountId = transferTx.accountId)) is TransactionOperationResult.Error)
    }

    // =========================================================================
    // MODULE D: Loans (Borrowed, over-payment guard, deletion reverses payments)
    // =========================================================================

    @Test
    fun `loan borrowed repayment and deletion reverses all payment journals cleanly`() = runBlocking {
        val now = ts(2026, 12, 29)
        val wallet = repo.insertAccount(Account(name = "Cash", nameBn = "ক্যাশ", type = AccountType.CASH, initialBalance = 0.0))

        val borrowed = repo.recordLoanCreation(
            personName = "Karim",
            phone = "01811000000",
            type = LoanType.BORROWED,
            principalAmount = 5_000.0,
            accountId = wallet,
            date = now
        )
        val loanId = (borrowed as TransactionOperationResult.Success).id
        assertEquals(500_000L, repo.calculateAccountBalancePoysha(wallet))

        val loan = db.financeDao().getLoanById(loanId)!!
        // Over-payment rejected
        assertTrue(repo.recordLoanPayment(loan, 6_000.0, wallet, now, "") is TransactionOperationResult.Error)

        // Partial repayment of ৳2,000 leaves ৳3,000 remaining
        assertTrue(repo.recordLoanPayment(loan, 2_000.0, wallet, now, "Part 1") is TransactionOperationResult.Success)
        assertEquals(300_000L, repo.calculateAccountBalancePoysha(wallet))
        val afterPart1 = db.financeDao().getLoanById(loanId)!!
        assertEquals(3_000.0, afterPart1.remainingAmount, 0.0)

        // Deleting loan reverses BOTH loan creation AND loan payment journals
        repo.deleteLoanWithHistory(afterPart1)
        val entries = db.ledgerDao().getAllJournalEntriesSnapshot()
        val reversalCount = entries.count { it.entryType == JournalEntryType.REVERSAL }
        assertEquals(2, reversalCount)
    }

    // =========================================================================
    // MODULE E: Notification Auto Detection (bKash, Nagad, DBBL, City Bank, NRBC, OTP, dup)
    // =========================================================================

    @Test
    fun `notification parser detects supported banks transfers blocks OTP and deduplicates TrxID`() = runBlocking {
        // bKash received
        val bkash = BankMessageParser.parse(
            senderTitle = "bKash",
            bodyText = "You have received Tk 2,500.00 from 01712345678. Fee Tk 0.00. Balance Tk 5,500.00. TrxID BK123ABC45"
        )
        assertNotNull(bkash)
        assertEquals("bKash", bkash!!.sourceApp)
        assertEquals(TransactionType.INCOME, bkash.type)
        assertEquals(2500.0, bkash.amount, 0.0)
        assertEquals("BK123ABC45", bkash.trxId)

        // Nagad cash out
        val nagad = BankMessageParser.parse(
            senderTitle = "Nagad",
            bodyText = "Cash Out Tk 1,000.00 to 01812345678. Fee Tk 14.50. Balance Tk 3,200.00. TxnID NGD987654"
        )
        assertNotNull(nagad)
        assertEquals("Nagad", nagad!!.sourceApp)
        assertEquals(TransactionType.EXPENSE, nagad.type)
        assertEquals(1000.0, nagad.amount, 0.0)
        assertEquals(14.5, nagad.fee, 0.0)
        assertEquals("NGD987654", nagad.trxId)

        // DBBL debited
        val dbbl = BankMessageParser.parse(
            senderTitle = "DBBL",
            bodyText = "Your A/C XX1234 debited by BDT 1,500.00 at Shwapno. Avl Bal BDT 12,000.00. TrxID DBBL556677"
        )
        assertNotNull(dbbl)
        assertEquals("DBBL", dbbl!!.sourceApp)
        assertEquals("1234", dbbl.accountLast4)
        assertEquals(TransactionType.EXPENSE, dbbl.type)
        assertEquals("DBBL556677", dbbl.trxId)

        // City Bank NPSB transfer (regression test for bank-to-bank transfer classification)
        val cityTransfer = BankMessageParser.parse(
            senderTitle = "City Bank",
            bodyText = "BDT 3,000.00 NPSB fund transfer to A/C *4321 completed. TrxID CTB445566. Avl Bal BDT 9,000.00"
        )
        assertNotNull(cityTransfer)
        assertEquals("City Bank", cityTransfer!!.sourceApp)
        assertEquals(TransactionType.TRANSFER, cityTransfer.type)
        assertEquals("CTB445566", cityTransfer.trxId)

        // NRBC Bank brand recognition (regression test)
        val nrbc = BankMessageParser.parse(
            senderTitle = "NRBC Bank",
            bodyText = "Your A/C *7788 credited by BDT 4,500.00. Avl Bal BDT 14,500.00. Ref NRBC998877"
        )
        assertNotNull(nrbc)
        assertEquals("NRBC Bank", nrbc!!.sourceApp)
        assertEquals(TransactionType.INCOME, nrbc.type)
        assertEquals("7788", nrbc.accountLast4)

        // OTP must be blocked
        assertNull(BankMessageParser.parse("bKash", "Your OTP is 482910. Never share this verification code."))
        assertNull(BankMessageParser.parse("City Bank", "Your PIN is 1234 for Citytouch login."))

        // Pending duplicate TrxID rejected via UNIQUE dedupKey and does NOT affect wallet balance
        val wallet = repo.insertAccount(Account(name = "bKash", nameBn = "বিকাশ", type = AccountType.BKASH, initialBalance = 1_000.0))
        val pending1 = PendingTransaction(
            sourceApp = bkash.sourceApp,
            senderTitle = bkash.senderTitle,
            type = bkash.type,
            amount = bkash.amount,
            trxId = bkash.trxId,
            dedupKey = bkash.dedupKey,
            status = PendingTxStatus.PENDING
        )
        val id1 = repo.insertPendingTransaction(pending1)
        val id2 = repo.insertPendingTransaction(pending1.copy(id = 0))
        assertTrue(id1 > 0L)
        assertEquals(-1L, id2) // Duplicate ignored!
        assertEquals(100_000L, repo.calculateAccountBalancePoysha(wallet)) // Balance untouched while pending
    }

    // =========================================================================
    // MODULE F: Reports (Daily, Weekly, Monthly, Yearly, Custom, Category, Wallet)
    // =========================================================================

    @Test
    fun `reports calculate exact poysha totals across daily weekly monthly yearly and custom ranges`() {
        val catFood = 1L
        val catSalary = 2L
        val walletCash = 10L
        val walletBank = 20L

        val txs = listOf(
            Transaction(id = 1, type = TransactionType.INCOME, amount = 10_000.10, accountId = walletBank, categoryId = catSalary, date = ts(2026, 12, 1)),
            Transaction(id = 2, type = TransactionType.EXPENSE, amount = 1_500.25, accountId = walletCash, categoryId = catFood, date = ts(2026, 12, 28)),
            Transaction(id = 3, type = TransactionType.EXPENSE, amount = 500.15, accountId = walletCash, categoryId = catFood, date = ts(2026, 12, 29)),
            Transaction(id = 4, type = TransactionType.TRANSFER, amount = 3_000.00, accountId = walletBank, toAccountId = walletCash, date = ts(2026, 12, 29)),
            Transaction(id = 5, type = TransactionType.EXPENSE, amount = 999.00, accountId = walletBank, categoryId = catFood, date = ts(2025, 6, 15))
        )

        // Daily (2026-12-29)
        val daily = LedgerEngine.calculatePeriodTotalsPoysha(txs, ts(2026, 12, 29, 0), ts(2026, 12, 29, 23))
        assertEquals(0L, daily.incomePoysha)
        assertEquals(50_015L, daily.expensePoysha)
        assertEquals(300_000L, daily.transferVolumePoysha)

        // Monthly (Dec 2026)
        val monthly = LedgerEngine.calculatePeriodTotalsPoysha(txs, ts(2026, 12, 1, 0), ts(2026, 12, 31, 23))
        assertEquals(1_000_010L, monthly.incomePoysha)
        assertEquals(200_040L, monthly.expensePoysha)
        assertEquals(799_970L, monthly.netSavingsPoysha)

        // Yearly (2026 excludes 2025 item)
        val yearly = LedgerEngine.calculatePeriodTotalsPoysha(txs, ts(2026, 1, 1, 0), ts(2026, 12, 31, 23))
        assertEquals(monthly.expensePoysha, yearly.expensePoysha)

        // Custom (2025-01-01 to 2026-12-31 includes 2025 item)
        val custom = LedgerEngine.calculatePeriodTotalsPoysha(txs, ts(2025, 1, 1, 0), ts(2026, 12, 31, 23))
        assertEquals(299_940L, custom.expensePoysha)
    }

    // =========================================================================
    // MODULE G: Backup & Security (Encrypted round-trip, tamper, PIN lockout)
    // =========================================================================

    @Test
    fun `encrypted backup restores intact rejects wrong password and tamper and PIN locks out after 5 attempts`() = runBlocking {
        val wallet = repo.insertAccount(Account(name = "Main Bank", nameBn = "ব্যাংক", type = AccountType.BANK, initialBalance = 7_500.0))
        repo.recordIncome(2_500.0, wallet, null, ts(2026, 12, 29), "Bonus")

        val snapshot = repo.createBackupSnapshot()
        val encRes = EncryptedBackupManager.createEncryptedBackup(snapshot, "StrongPass#2026")
        assertTrue(encRes is BackupResult.Success)
        val encryptedJson = (encRes as BackupResult.Success).value

        // Wrong password fails
        val wrongPw = EncryptedBackupManager.decryptAndValidateBackup(encryptedJson, "WrongPass123")
        assertTrue(wrongPw is BackupResult.Error)

        // Tampered payload fails
        val tampered = encryptedJson.replace("\"sha256\": \"", "\"sha256\": \"00")
        val tamperedRes = EncryptedBackupManager.decryptAndValidateBackup(tampered, "StrongPass#2026")
        assertTrue(tamperedRes is BackupResult.Error)

        // Valid restore succeeds and preserves exact balance
        val okRes = EncryptedBackupManager.decryptAndValidateBackup(encryptedJson, "StrongPass#2026")
        assertTrue(okRes is BackupResult.Success)
        val restored = (okRes as BackupResult.Success).value.snapshot
        assertEquals(1, restored.accounts.size)
        assertEquals(1, restored.transactions.size)

        // PIN hashing + 5-attempt lockout
        BiometricAuthManager.clearPin(context)
        assertFalse(BiometricAuthManager.setPin(context, "12")) // Too short
        assertTrue(BiometricAuthManager.setPin(context, "4321"))
        val t0 = 1_000_000L
        assertTrue(BiometricAuthManager.verifyPin(context, "4321", t0) is PinVerifyResult.Success)
        repeat(4) { i ->
            val res = BiometricAuthManager.verifyPin(context, "9999", t0 + i)
            assertTrue(res is PinVerifyResult.Invalid)
        }
        assertTrue(BiometricAuthManager.verifyPin(context, "9999", t0 + 4) is PinVerifyResult.LockedOut)
        assertTrue(BiometricAuthManager.verifyPin(context, "4321", t0 + 10_000L) is PinVerifyResult.LockedOut)
        assertTrue(BiometricAuthManager.verifyPin(context, "4321", t0 + 35_000L) is PinVerifyResult.Success)
    }

    // =========================================================================
    // MODULE H: Language & Currency (EN/BN digits, negative sign, full month names)
    // =========================================================================

    @Test
    fun `language and currency formatting handles Bengali digits negative signs and full month names`() {
        // Negative sign placement regression test
        assertEquals("-৳ 500.00", CurrencyFormatter.format(-500.0, false))
        assertEquals("-৳ ৫০০.০০", CurrencyFormatter.format(-500.0, true))
        assertEquals("-৳ 500", CurrencyFormatter.formatCompact(-500.0, false))
        assertEquals("-৳ ৫০০", CurrencyFormatter.formatCompact(-500.0, true))

        // Positive values
        assertEquals("৳ 10,000.50", CurrencyFormatter.format(10_000.5, false))
        assertEquals("৳ ১০,০০০.৫০", CurrencyFormatter.format(10_000.5, true))

        // Bengali month name replacement regression test (was producing "জানুuary ২০২৬")
        assertEquals("জানুয়ারি ২০২৬", CurrencyFormatter.formatMonthYear("2026-01", true))
        assertEquals("ফেব্রুয়ারি ২০২৬", CurrencyFormatter.formatMonthYear("2026-02", true))
        assertEquals("ডিসেম্বর ২০২৬", CurrencyFormatter.formatMonthYear("2026-12", true))
        assertEquals("January 2026", CurrencyFormatter.formatMonthYear("2026-01", false))

        // Bengali digit amount parsing (was broken by toDoubleOrNull in input dialogs)
        assertEquals(1_000_050L, Money.parseToPoysha("৳ ১০,০০০.৫০"))
        assertEquals(50_000L, Money.parseToPoysha("৫০০"))
        assertNull(Money.parseToPoysha("10..5"))
        assertNull(Money.parseToPoysha(""))

        // Digit round-trip
        assertEquals("0123456789", CurrencyFormatter.toEnglishDigits("০১২৩৪৫৬৭৮৯"))
        assertEquals("০১২৩৪৫৬৭৮৯", CurrencyFormatter.toBengaliDigits("0123456789"))
    }
}
