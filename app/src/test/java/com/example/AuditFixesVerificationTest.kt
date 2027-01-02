package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.P2pPaymentRequest
import com.example.data.model.P2pQrHelper
import com.example.data.repository.FinanceRepository
import com.example.data.repository.TransactionOperationResult
import com.example.ui.components.WalletCategory
import com.example.ui.components.WalletHierarchyHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class AuditFixesVerificationTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: FinanceRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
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

    @Test
    fun singleCashWalletRule_rejectsSecondActiveCashOnInsertAndUpdate() = runBlocking {
        val cashId = repo.insertAccount(
            Account(
                name = "Cash",
                nameBn = "ক্যাশ",
                type = AccountType.CASH,
                initialBalance = 1000.0,
                colorHex = "#1B5E20",
                iconName = "payments"
            )
        )
        assertTrue(cashId > 0L)

        var duplicateInsertRejected = false
        try {
            repo.insertAccount(
                Account(
                    name = "Cash Backup",
                    nameBn = "ক্যাশ ২",
                    type = AccountType.CASH,
                    initialBalance = 500.0,
                    colorHex = "#1B5E20",
                    iconName = "payments"
                )
            )
        } catch (_: IllegalStateException) {
            duplicateInsertRejected = true
        }
        assertTrue("Second active Cash wallet must be rejected", duplicateInsertRejected)

        val bankId = repo.insertAccount(
            Account(
                name = "Eastern Bank",
                nameBn = "ইস্টার্ন ব্যাংক",
                type = AccountType.BANK,
                initialBalance = 2000.0,
                colorHex = "#0D47A1",
                iconName = "account_balance"
            )
        )
        val bankAccount = db.financeDao().getAccountById(bankId)!!
        var duplicateUpdateRejected = false
        try {
            repo.updateAccount(bankAccount.copy(type = AccountType.CASH))
        } catch (_: IllegalStateException) {
            duplicateUpdateRejected = true
        }
        assertTrue("Updating another wallet to CASH when active Cash exists must fail", duplicateUpdateRejected)

        val archivedCashId = db.financeDao().insertAccount(
            Account(
                name = "Old Archived Cash",
                nameBn = "পুরাতন ক্যাশ",
                type = AccountType.CASH,
                initialBalance = 250.0,
                colorHex = "#1B5E20",
                iconName = "payments",
                isArchived = true
            )
        )
        val archivedCash = db.financeDao().getAccountById(archivedCashId)!!
        var duplicateRestoreRejected = false
        try {
            repo.restoreAccount(archivedCash)
        } catch (_: IllegalStateException) {
            duplicateRestoreRejected = true
        }
        assertTrue("Restoring archived Cash wallet when active Cash exists must fail", duplicateRestoreRejected)
    }

    @Test
    fun p2pQrPayload_roundTripsAndRejectsInvalidPayloads() {
        val payload = P2pQrHelper.buildPayload(
            requestId = "REQ-123456",
            requesterUserId = "USR-100",
            requesterName = "Akash",
            payerUserId = "USR-200",
            amountPoysha = 15050L,
            note = "Dinner split"
        )
        val parsed = P2pQrHelper.parsePayload(payload)
        assertNotNull(parsed)
        assertEquals("REQ-123456", parsed!!.requestId)
        assertEquals("USR-100", parsed.requesterUserId)
        assertEquals("Akash", parsed.requesterName)
        assertEquals("USR-200", parsed.payerUserId)
        assertEquals(15050L, parsed.amountPoysha)
        assertEquals("Dinner split", parsed.note)

        assertNull(P2pQrHelper.parsePayload("not json"))
        assertNull(P2pQrHelper.parsePayload("""{"t":"WRONG","rid":"R1","from":"U1","amt":100}"""))
        assertNull(P2pQrHelper.parsePayload("""{"t":"MY_FINANCE_P2P_REQUEST","rid":"R1","from":"U1","amt":0}"""))
    }

    @Test
    fun p2pAccept_checksBalanceStrictlyAndPersistsInvoiceOnSettlement() = runBlocking {
        val walletId = repo.insertAccount(
            Account(
                name = "bKash",
                nameBn = "বিকাশ",
                type = AccountType.BKASH,
                initialBalance = 500.0,
                colorHex = "#D12053",
                iconName = "phone_android"
            )
        )

        val tooHighReq = repo.createP2pPaymentRequest(
            requesterUserId = "USR-REQ",
            requesterName = "Requester",
            payerUserId = "USR-PAY",
            amount = 800.0,
            note = "Rent"
        )!!
        val insufficientResult = repo.acceptP2pPaymentRequest(
            requestId = tooHighReq.requestId,
            payerAccountId = walletId,
            payerUserId = "USR-PAY",
            payerName = "Payer"
        )
        assertTrue(insufficientResult is TransactionOperationResult.InsufficientFunds)
        val afterFail = repo.allP2pRequests.first().first { it.requestId == tooHighReq.requestId }
        assertEquals(P2pPaymentRequest.STATUS_PENDING, afterFail.status)
        assertEquals(0, repo.allInvoices.first().size)

        val validReq = repo.createP2pPaymentRequest(
            requesterUserId = "USR-REQ",
            requesterName = "Requester",
            payerUserId = "USR-PAY",
            amount = 250.0,
            note = "Coffee"
        )!!
        val okResult = repo.acceptP2pPaymentRequest(
            requestId = validReq.requestId,
            payerAccountId = walletId,
            payerUserId = "USR-PAY",
            payerName = "Payer"
        )
        assertTrue(okResult is TransactionOperationResult.Success)
        val afterSuccess = repo.allP2pRequests.first().first { it.requestId == validReq.requestId }
        assertEquals(P2pPaymentRequest.STATUS_ACCEPTED, afterSuccess.status)
        assertNotNull(afterSuccess.invoiceNumber)
        assertEquals(1, repo.allInvoices.first().size)
        val createdInvoice = repo.allInvoices.first().first()
        assertEquals(25000L, createdInvoice.amountPoysha)

        val exportedPath = "content://downloads/public_downloads/${createdInvoice.invoiceNumber}.pdf"
        repo.updateInvoicePdfPath(createdInvoice.invoiceNumber, exportedPath)
        val updatedInvoice = repo.allInvoices.first().first { it.invoiceNumber == createdInvoice.invoiceNumber }
        assertEquals(exportedPath, updatedInvoice.pdfFilePath)
    }

    @Test
    fun walletHierarchyHelper_classifiesCategoriesCleanly() {
        val cash = Account(1, "Cash", "ক্যাশ", AccountType.CASH, 500.0, colorHex = "#1B5E20", iconName = "payments")
        val bank = Account(2, "City Bank", "সিটি ব্যাংক", AccountType.BANK, 2000.0, colorHex = "#0D47A1", iconName = "account_balance")
        val mfs = Account(3, "bKash", "বিকাশ", AccountType.BKASH, 700.0, colorHex = "#D12053", iconName = "phone_android")
        val crypto = Account(4, "Binance", "বাইনান্স", AccountType.OTHER, 300.0, colorHex = "#D97706", iconName = "currency_bitcoin")

        val overview = WalletHierarchyHelper.buildOverview(
            accounts = listOf(cash, bank, mfs, crypto),
            accountBalances = mapOf(1L to 500.0, 2L to 2000.0, 3L to 700.0, 4L to 300.0)
        )
        assertEquals(50000L, overview.cashPoysha)
        assertEquals(200000L, overview.bankPoysha)
        assertEquals(70000L, overview.mfsPoysha)
        assertEquals(30000L, overview.cryptoPoysha)
        assertEquals(WalletCategory.CASH, overview.categories.first { it.category == WalletCategory.CASH }.category)
        assertEquals(1, overview.categories.first { it.category == WalletCategory.BANK }.accounts.size)
    }
}
