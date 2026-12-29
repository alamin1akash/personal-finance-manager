package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.LoanType
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.TransactionType
import com.example.data.repository.FamilyAndSyncRepository
import com.example.data.repository.FinanceRepository
import com.example.data.repository.TransactionOperationResult
import com.example.domain.LedgerEngine
import com.example.domain.Money
import com.example.security.BackupResult
import com.example.security.EncryptedBackupManager
import com.example.util.BankMessageParser
import com.example.util.BiometricAuthManager
import com.example.util.PinVerifyResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinanceAcceptanceTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: FinanceRepository
    private val now = 1_735_000_000_000L

    @Before
    fun setup() {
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

    @Test
    fun moneyPoysha_exactArithmeticAndBengaliParsing() {
        val a = Money.parseToPoysha("0.10")!!
        val b = Money.parseToPoysha("0.20")!!
        assertEquals(30L, Money.add(a, b))
        assertEquals(1_000_050L, Money.parseToPoysha("৳ ১০,০০০.৫০"))
        assertEquals("৳ 10,000.50", Money.formatPoysha(1_000_050L, isBengali = false))
    }

    @Test
    fun acceptance1_to_4_incomeExpenseTransferAndExcludedTotals() = runBlocking {
        val cashId = repository.insertAccount(
            Account(name = "Cash", nameBn = "ক্যাশ", type = AccountType.CASH, initialBalance = 0.0, colorHex = "#2E7D32", iconName = "payments")
        )
        val bkashId = repository.insertAccount(
            Account(name = "bKash", nameBn = "বিকাশ", type = AccountType.BKASH, initialBalance = 0.0, colorHex = "#D12053", iconName = "phone_android")
        )
        val salaryCat = repository.insertCategory(
            Category(name = "Salary", nameBn = "বেতন", type = CategoryType.INCOME, iconName = "payments", colorHex = "#2E7D32")
        )
        val foodCat = repository.insertCategory(
            Category(name = "Food", nameBn = "খাবার", type = CategoryType.EXPENSE, iconName = "restaurant", colorHex = "#E65100")
        )

        // 1. Income ৳10,000 -> Balance increases by ৳10,000
        val incRes = repository.recordIncome(10_000.0, cashId, salaryCat, now, "Monthly Salary")
        assertTrue(incRes is TransactionOperationResult.Success)
        assertEquals(1_000_000L, repository.calculateAccountBalancePoysha(cashId))

        // 2. Expense ৳2,000 -> Balance decreases by ৳2,000
        val expRes = repository.recordExpense(2_000.0, cashId, foodCat, now + 1000, "Groceries")
        assertTrue(expRes is TransactionOperationResult.Success)
        assertEquals(800_000L, repository.calculateAccountBalancePoysha(cashId))

        // 3. Transfer ৳3,000 -> Sender decreases & receiver increases by ৳3,000
        val trfRes = repository.executeTransfer(cashId, bkashId, 3_000.0, now + 2000, "Top-up bKash")
        assertTrue(trfRes is TransactionOperationResult.Success)
        assertEquals(500_000L, repository.calculateAccountBalancePoysha(cashId))
        assertEquals(300_000L, repository.calculateAccountBalancePoysha(bkashId))

        // 4. Transfer must NOT affect income or expense totals
        val txs = db.financeDao().getAllTransactionsSnapshot()
        val totals = LedgerEngine.calculatePeriodTotalsPoysha(txs)
        assertEquals(1_000_000L, totals.incomePoysha)
        assertEquals(200_000L, totals.expensePoysha)
        assertEquals(300_000L, totals.transferVolumePoysha)

        // Verify every posted journal entry balances strictly
        val entries = db.ledgerDao().getAllJournalEntriesSnapshot()
        assertEquals(3, entries.size)
        for (entry in entries) {
            val lines = db.ledgerDao().getLinesForEntry(entry.id)
            assertTrue("Journal #${entry.id} must balance", LedgerEngine.isBalanced(lines))
        }
    }

    @Test
    fun acceptance5_duplicateTrxIdBlocked() = runBlocking {
        val sms = "You have received Tk 1,500.00 from 01711223344. Fee Tk 0.00. Balance Tk 5,500.00. TrxID ABC123XYZ"
        val p1 = BankMessageParser.parse("bKash", sms, timestamp = now)
        val p2 = BankMessageParser.parse("bKash", sms, timestamp = now + 5000)
        assertNotNull(p1)
        assertNotNull(p2)
        assertEquals(p1!!.dedupKey, p2!!.dedupKey)

        val row1 = repository.insertPendingTransaction(
            PendingTransaction(
                sourceApp = p1.sourceApp,
                senderTitle = p1.senderTitle,
                type = p1.type,
                amount = p1.amount,
                trxId = p1.trxId,
                dedupKey = p1.dedupKey,
                detectedAt = now
            )
        )
        val row2 = repository.insertPendingTransaction(
            PendingTransaction(
                sourceApp = p2.sourceApp,
                senderTitle = p2.senderTitle,
                type = p2.type,
                amount = p2.amount,
                trxId = p2.trxId,
                dedupKey = p2.dedupKey,
                detectedAt = now + 5000
            )
        )
        assertTrue(row1 > 0L)
        assertEquals(-1L, row2)
    }

    @Test
    fun acceptance6_otpNotificationBlocked() {
        val otpMsg = "Your bKash verification OTP code is 482910. Never share your PIN or OTP with anyone."
        val parsed = BankMessageParser.parse("bKash", otpMsg, timestamp = now)
        assertNull(parsed)
    }

    @Test
    fun acceptance7_loanRepaymentReducesBalanceWithoutAffectingIncomeExpense() = runBlocking {
        val bankId = repository.insertAccount(
            Account(name = "DBBL", nameBn = "ডাচ্-বাংলা", type = AccountType.BANK, initialBalance = 20_000.0, colorHex = "#1565C0", iconName = "account_balance")
        )
        val loanRes = repository.recordLoanCreation(
            personName = "Rahim",
            phone = "01700000000",
            type = LoanType.LENT,
            principalAmount = 5_000.0,
            accountId = bankId,
            date = now
        )
        assertTrue(loanRes is TransactionOperationResult.Success)
        val loanId = (loanRes as TransactionOperationResult.Success).id
        assertEquals(1_500_000L, repository.calculateAccountBalancePoysha(bankId))

        val loan = db.financeDao().getLoanById(loanId)!!
        val payRes = repository.recordLoanPayment(loan, 2_000.0, bankId, now + 1000, "Partial return")
        assertTrue(payRes is TransactionOperationResult.Success)

        val updatedLoan = db.financeDao().getLoanById(loanId)!!
        assertEquals(300_000L, LedgerEngine.calculateLoanRemainingPoysha(updatedLoan, db.financeDao().getAllLoanPaymentsSnapshot()))
        assertEquals(1_700_000L, repository.calculateAccountBalancePoysha(bankId))

        val totals = LedgerEngine.calculatePeriodTotalsPoysha(db.financeDao().getAllTransactionsSnapshot())
        assertEquals(0L, totals.incomePoysha)
        assertEquals(0L, totals.expensePoysha)
    }

    @Test
    fun acceptance8_pendingNotificationDoesNotAffectConfirmedBalance() = runBlocking {
        val bkashId = repository.insertAccount(
            Account(name = "bKash", nameBn = "বিকাশ", type = AccountType.BKASH, initialBalance = 1_000.0, colorHex = "#D12053", iconName = "phone_android")
        )
        repository.insertPendingTransaction(
            PendingTransaction(
                sourceApp = "bKash",
                senderTitle = "bKash",
                type = TransactionType.INCOME,
                amount = 5_000.0,
                matchedAccountId = bkashId,
                status = PendingTxStatus.PENDING,
                dedupKey = "pending_test_key_1",
                detectedAt = now
            )
        )
        assertEquals(100_000L, repository.calculateAccountBalancePoysha(bkashId))
    }

    @Test
    fun acceptance9_encryptedBackupRestoreIntegrityAndTamperRejection() = runBlocking {
        val cashId = repository.insertAccount(
            Account(name = "Cash", nameBn = "ক্যাশ", type = AccountType.CASH, initialBalance = 500.0, colorHex = "#2E7D32", iconName = "payments")
        )
        repository.recordIncome(4_500.0, cashId, null, now, "Freelance")
        val originalBalancePoysha = repository.calculateAccountBalancePoysha(cashId)
        assertEquals(500_000L, originalBalancePoysha)

        val snapshot = repository.createBackupSnapshot()
        val encRes = EncryptedBackupManager.createEncryptedBackup(snapshot, "StrongPass!99")
        assertTrue(encRes is BackupResult.Success)
        val envelope = (encRes as BackupResult.Success).value

        // Wrong password must fail
        val badPass = EncryptedBackupManager.decryptAndValidateBackup(envelope, "WrongPass123")
        assertTrue(badPass is BackupResult.Error)

        // Tampered checksum must fail
        val tampered = JSONObject(envelope).apply { put("sha256", "0".repeat(64)) }.toString()
        val tamperedRes = EncryptedBackupManager.decryptAndValidateBackup(tampered, "StrongPass!99")
        assertTrue(tamperedRes is BackupResult.Error)

        // Wipe DB and restore from valid encrypted backup
        val emptySnapshot = snapshot.copy(
            accounts = emptyList(),
            transactions = emptyList(),
            journalEntries = emptyList(),
            journalLines = emptyList()
        )
        repository.restoreFromBackupSnapshot(emptySnapshot)
        assertEquals(0, db.financeDao().getAccountCount())

        val validDec = EncryptedBackupManager.decryptAndValidateBackup(envelope, "StrongPass!99")
        assertTrue(validDec is BackupResult.Success)
        repository.restoreFromBackupSnapshot((validDec as BackupResult.Success).value.snapshot)

        assertEquals(500_000L, repository.calculateAccountBalancePoysha(cashId))
        assertEquals(1, db.ledgerDao().getAllJournalEntriesSnapshot().size)
    }

    @Test
    fun editAndDeleteCreateImmutableRevisionsAndReversalJournals() = runBlocking {
        val accId = repository.insertAccount(
            Account(name = "Wallet", nameBn = "ওয়ালেট", type = AccountType.CASH, initialBalance = 0.0, colorHex = "#2E7D32", iconName = "payments")
        )
        val res = repository.recordIncome(1_000.0, accId, null, now, "Initial")
        val txId = (res as TransactionOperationResult.Success).id
        val tx = db.financeDao().getTransactionById(txId)!!

        repository.updateTransactionWithValidation(tx.copy(amount = 1_500.0, note = "Corrected"), "Typo fix")
        assertEquals(150_000L, repository.calculateAccountBalancePoysha(accId))

        val revisionsAfterEdit = db.ledgerDao().getAllRevisionsSnapshot()
        assertEquals(1, revisionsAfterEdit.size)
        assertEquals("EDIT", revisionsAfterEdit[0].action)
        assertEquals(100_000L, revisionsAfterEdit[0].previousAmountPoysha)
        assertEquals(150_000L, revisionsAfterEdit[0].newAmountPoysha)

        val entries = db.ledgerDao().getAllJournalEntriesSnapshot()
        assertTrue(entries.any { it.reversalOfEntryId != null })
        for (entry in entries) {
            assertTrue(LedgerEngine.isBalanced(db.ledgerDao().getLinesForEntry(entry.id)))
        }
    }

    @Test
    fun pinLockHashesAndLocksOutAfterFiveWrongAttempts() {
        BiometricAuthManager.clearPin(context)
        assertEquals(PinVerifyResult.NotConfigured, BiometricAuthManager.verifyPin(context, "1234"))

        assertTrue(BiometricAuthManager.setPin(context, "4826"))
        assertEquals(PinVerifyResult.Success, BiometricAuthManager.verifyPin(context, "4826", nowMs = 1_000L))

        repeat(4) { attempt ->
            val r = BiometricAuthManager.verifyPin(context, "0000", nowMs = 2_000L)
            assertTrue(r is PinVerifyResult.Invalid)
            assertEquals(4 - attempt, (r as PinVerifyResult.Invalid).remainingAttempts)
        }
        val locked = BiometricAuthManager.verifyPin(context, "0000", nowMs = 2_000L)
        assertTrue(locked is PinVerifyResult.LockedOut)

        // Even correct PIN is rejected during lockout window
        val stillLocked = BiometricAuthManager.verifyPin(context, "4826", nowMs = 5_000L)
        assertTrue(stillLocked is PinVerifyResult.LockedOut)

        // Succeeds after 30s lockout expires
        assertEquals(PinVerifyResult.Success, BiometricAuthManager.verifyPin(context, "4826", nowMs = 35_000L))
    }

    @Test
    fun familyRepositoryPreparesLocalOnlyOutbox() = runBlocking {
        val familyRepo = FamilyAndSyncRepository(db.ledgerDao())
        assertEquals(false, familyRepo.syncGateway.isEnabled)
        val groupId = familyRepo.createFamilyGroup("My Family", "Tanvir")
        assertTrue(groupId > 0L)
        val groups = familyRepo.familyGroups.first()
        assertEquals(1, groups.size)
        assertEquals(8, groups[0].inviteCode.length)
        assertEquals(1, familyRepo.pendingOutboxCount.first())
    }

    @Test
    fun roomMigrations_1_to_5_preserveSchemaAndExecuteCleanly() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name("migration_test_v1_v5.db")
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE accounts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, nameBn TEXT NOT NULL, type TEXT NOT NULL, initialBalance REAL NOT NULL, colorHex TEXT NOT NULL, iconName TEXT NOT NULL, isArchived INTEGER NOT NULL, createdAt INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, amount REAL NOT NULL, accountId INTEGER NOT NULL, toAccountId INTEGER, categoryId INTEGER, date INTEGER NOT NULL, note TEXT NOT NULL, isLoanRelated INTEGER NOT NULL, loanId INTEGER)"
                        )
                        db.execSQL(
                            "CREATE TABLE loans (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, personName TEXT NOT NULL, phone TEXT NOT NULL, type TEXT NOT NULL, principalAmount REAL NOT NULL, paidAmount REAL NOT NULL, accountId INTEGER NOT NULL, dueDate INTEGER, note TEXT NOT NULL, status TEXT NOT NULL, createdAt INTEGER NOT NULL)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val sqlDb = helper.writableDatabase
        sqlDb.execSQL("INSERT INTO accounts (name, nameBn, type, initialBalance, colorHex, iconName, isArchived, createdAt) VALUES ('Cash','ক্যাশ','CASH',1000.0,'#2E7D32','payments',0,1700000000000)")

        AppDatabase.MIGRATION_1_2.migrate(sqlDb)
        AppDatabase.MIGRATION_2_3.migrate(sqlDb)
        AppDatabase.MIGRATION_3_4.migrate(sqlDb)
        AppDatabase.MIGRATION_4_5.migrate(sqlDb)

        val tables = mutableSetOf<String>()
        sqlDb.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) tables.add(c.getString(0))
        }
        assertTrue(tables.contains("pending_transactions"))
        assertTrue(tables.contains("journal_entries"))
        assertTrue(tables.contains("journal_lines"))
        assertTrue(tables.contains("transaction_revisions"))
        assertTrue(tables.contains("subcategories"))
        assertTrue(tables.contains("sync_outbox"))
        assertTrue(tables.contains("family_groups"))
        assertTrue(tables.contains("family_members"))
        assertTrue(tables.contains("shared_wallet_permissions"))
        assertTrue(tables.contains("allowance_requests"))

        sqlDb.query("SELECT initialBalance, last4Digits FROM accounts WHERE name='Cash'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1000.0, c.getDouble(0), 0.001)
            assertEquals("", c.getString(1))
        }
        helper.close()
        context.deleteDatabase("migration_test_v1_v5.db")
    }
}
